package org.fossify.messages.adapters

import android.annotation.SuppressLint
import android.graphics.Typeface
import android.os.Parcelable
import android.util.TypedValue
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.updateLayoutParams
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.qtalk.recyclerviewfastscroller.RecyclerViewFastScroller
import org.fossify.commons.adapters.MyRecyclerViewListAdapter
import org.fossify.commons.extensions.applyColorFilter
import org.fossify.commons.extensions.beVisibleIf
import org.fossify.commons.extensions.formatDateOrTime
import org.fossify.commons.extensions.getContrastColor
import org.fossify.commons.extensions.getTextSize
import org.fossify.commons.extensions.setupViewBackground
import org.fossify.commons.helpers.SimpleContactsHelper
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.commons.views.MyRecyclerView
import org.fossify.messages.R
import org.fossify.messages.activities.SimpleActivity
import org.fossify.messages.databinding.ItemConversationBinding
import org.fossify.messages.extensions.config
import org.fossify.messages.extensions.getAllDrafts
import org.fossify.messages.extensions.getInitialsAvatar
import org.fossify.messages.models.Conversation

@Suppress("LeakingThis")
abstract class BaseConversationsAdapter(
    activity: SimpleActivity,
    recyclerView: MyRecyclerView,
    onRefresh: () -> Unit,
    itemClick: (Any) -> Unit,
) : MyRecyclerViewListAdapter<Conversation>(
    activity = activity,
    recyclerView = recyclerView,
    diffUtil = ConversationDiffCallback(),
    itemClick = itemClick,
    onRefresh = onRefresh
),
    RecyclerViewFastScroller.OnPopupTextUpdate {
    private var fontSize = activity.getTextSize()
    private var drafts = HashMap<Long, String>()

    private var recyclerViewState: Parcelable? = null

    // rgba(36,16,48,.62) - the read-state half of the weight+color pair; the unread half
    // reuses the existing textColor/properPrimaryColor properties, which already resolve to
    // the ElderBerry palette.
    private val ebInk62 = ContextCompat.getColor(activity, R.color.eb_ink_62)
    private val poppinsSemiBold = ResourcesCompat.getFont(activity, R.font.eb_poppins_semibold)!!
    private val poppinsBold = ResourcesCompat.getFont(activity, R.font.eb_poppins_bold)!!
    private val avatarDiameterPx = activity.resources.getDimensionPixelSize(R.dimen.eb_avatar_size)
    private val dotSizePx = activity.resources.getDimensionPixelSize(R.dimen.eb_dot_size)
    private val badgeSizePx = activity.resources.getDimensionPixelSize(R.dimen.eb_badge_size)

    init {
        setupDragListener(true)
        setHasStableIds(true)
        updateDrafts()

        registerAdapterDataObserver(object : RecyclerView.AdapterDataObserver() {
            override fun onChanged() = restoreRecyclerViewState()
            override fun onItemRangeMoved(fromPosition: Int, toPosition: Int, itemCount: Int) =
                restoreRecyclerViewState()

            override fun onItemRangeInserted(positionStart: Int, itemCount: Int) =
                restoreRecyclerViewState()
        })
    }

    @SuppressLint("NotifyDataSetChanged")
    fun updateFontSize() {
        fontSize = activity.getTextSize()
        notifyDataSetChanged()
    }

    fun updateConversations(
        newConversations: ArrayList<Conversation>,
        commitCallback: (() -> Unit)? = null,
    ) {
        saveRecyclerViewState()
        submitList(newConversations.toList(), commitCallback)
    }

    @SuppressLint("NotifyDataSetChanged")
    fun updateDrafts() {
        ensureBackgroundThread {
            val newDrafts = HashMap<Long, String>()
            fetchDrafts(newDrafts)
            activity.runOnUiThread {
                if (drafts.hashCode() != newDrafts.hashCode()) {
                    drafts = newDrafts
                    notifyDataSetChanged()
                }
            }
        }
    }

    override fun getSelectableItemCount() = itemCount

    protected fun getSelectedItems() = currentList.filter {
        selectedKeys.contains(it.hashCode())
    } as ArrayList<Conversation>

    override fun getIsItemSelectable(position: Int) = true

    override fun getItemSelectionKey(position: Int) = currentList.getOrNull(position)?.hashCode()

    override fun getItemKeyPosition(key: Int) = currentList.indexOfFirst { it.hashCode() == key }

    override fun onActionModeCreated() {}

    override fun onActionModeDestroyed() {}

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemConversationBinding.inflate(layoutInflater, parent, false)
        return createViewHolder(binding.root)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val conversation = getItem(position)
        holder.bindView(
            conversation,
            allowSingleClick = true,
            allowLongClick = false
        ) { itemView, _ ->
            setupView(itemView, conversation)
        }
        bindViewHolder(holder)
    }

    override fun getItemId(position: Int) = getItem(position).threadId

    override fun onViewRecycled(holder: ViewHolder) {
        super.onViewRecycled(holder)
        if (!activity.isDestroyed && !activity.isFinishing) {
            val itemView = ItemConversationBinding.bind(holder.itemView)
            Glide.with(activity).clear(itemView.conversationImage)
        }
    }

    private fun fetchDrafts(drafts: HashMap<Long, String>) {
        drafts.clear()
        for ((threadId, draft) in activity.getAllDrafts()) {
            drafts[threadId] = draft
        }
    }

    private fun setupView(view: View, conversation: Conversation) {
        ItemConversationBinding.bind(view).apply {
            root.setupViewBackground(activity)
            val smsDraft = drafts[conversation.threadId]
            draftIndicator.beVisibleIf(!smsDraft.isNullOrEmpty())
            draftIndicator.setTextColor(properPrimaryColor)

            pinIndicator.beVisibleIf(
                activity.config.pinnedConversations.contains(conversation.threadId.toString())
            )
            pinIndicator.applyColorFilter(textColor)

            conversationFrame.isSelected = selectedKeys.contains(conversation.hashCode())

            conversationAddress.apply {
                text = conversation.title
                setTextSize(TypedValue.COMPLEX_UNIT_PX, fontSize * NAME_SIZE_RATIO)
            }

            conversationBodyShort.apply {
                text = smsDraft ?: conversation.snippet
                setTextSize(TypedValue.COMPLEX_UNIT_PX, fontSize * PREVIEW_SIZE_RATIO)
            }

            conversationDate.apply {
                text = (conversation.date * 1000L).formatDateOrTime(
                    context = context,
                    hideTimeOnOtherDays = true,
                    showCurrentYear = false
                )

                setTextSize(TypedValue.COMPLEX_UNIT_PX, fontSize * TIMESTAMP_SIZE_RATIO)
            }

            // read/unread signal is a weight+color pair, kept together on both name and
            // preview: 700 Poppins Bold+ink when unread, 600 Poppins SemiBold+ink_62 when read.
            // The timestamp is spec'd as always-semibold regardless of read state - only its
            // colour follows the pair (byzantium unread, ink_62 read).
            val isUnread = !conversation.read
            val baseTypeface = if (isUnread) poppinsBold else poppinsSemiBold
            val style = if (conversation.isScheduled) {
                Typeface.create(baseTypeface, Typeface.ITALIC)
            } else {
                baseTypeface
            }
            val dateStyle = if (conversation.isScheduled) {
                Typeface.create(poppinsSemiBold, Typeface.ITALIC)
            } else {
                poppinsSemiBold
            }
            // the name's colour never changes with read state - only its weight does (bold vs
            // semibold, set above via style). Only the preview and timestamp swap between full
            // ink and the muted ink_62 gray, and they swap together so they always match.
            val previewColor = if (isUnread) textColor else ebInk62
            val timestampColor = if (isUnread) properPrimaryColor else ebInk62

            conversationAddress.typeface = style
            conversationBodyShort.typeface = style
            conversationDate.typeface = dateStyle

            conversationAddress.setTextColor(textColor)
            conversationBodyShort.setTextColor(previewColor)
            conversationDate.setTextColor(timestampColor)

            setupBadgeCount(unreadCountBadge, isUnread, conversation.unreadCount)

            // every avatar is the same brand colour, not Commons' per-contact hash palette -
            // used for both 1:1 and group conversations so the row treatment stays consistent
            val placeholder = activity.getInitialsAvatar(conversation.title, avatarDiameterPx)

            SimpleContactsHelper(activity).loadContactImage(
                path = conversation.photoUri,
                imageView = conversationImage,
                placeholderName = conversation.title,
                placeholderImage = placeholder
            )
        }
    }

    private fun setupBadgeCount(view: TextView, isUnread: Boolean, count: Int) {
        view.apply {
            beVisibleIf(isUnread)
            if (isUnread) {
                // the numbered badge lost the A/B test; dot is the default. Flip
                // SHOW_UNREAD_COUNT_BADGE to bring the number back if it's ever needed again.
                if (SHOW_UNREAD_COUNT_BADGE) {
                    updateLayoutParams<ViewGroup.LayoutParams> { width = badgeSizePx; height = badgeSizePx }
                    text = when {
                        count > MAX_UNREAD_BADGE_COUNT -> "$MAX_UNREAD_BADGE_COUNT+"
                        count == 0 -> ""
                        else -> count.toString()
                    }
                    setTextColor(properPrimaryColor.getContrastColor())
                } else {
                    updateLayoutParams<ViewGroup.LayoutParams> { width = dotSizePx; height = dotSizePx }
                    text = ""
                }
                background?.applyColorFilter(properPrimaryColor)
            }
        }
    }

    override fun onChange(position: Int) = currentList.getOrNull(position)?.title ?: ""

    private fun saveRecyclerViewState() {
        recyclerViewState = recyclerView.layoutManager?.onSaveInstanceState()
    }

    private fun restoreRecyclerViewState() {
        recyclerView.layoutManager?.onRestoreInstanceState(recyclerViewState)
    }

    private class ConversationDiffCallback : DiffUtil.ItemCallback<Conversation>() {
        override fun areItemsTheSame(oldItem: Conversation, newItem: Conversation): Boolean {
            return Conversation.areItemsTheSame(oldItem, newItem)
        }

        override fun areContentsTheSame(oldItem: Conversation, newItem: Conversation): Boolean {
            return Conversation.areContentsTheSame(oldItem, newItem)
        }
    }

    companion object {
        private const val MAX_UNREAD_BADGE_COUNT = 99

        // dot beat the numbered badge in the A/B test; flip this to bring the number back
        private const val SHOW_UNREAD_COUNT_BADGE = false

        // fontSize is Fossify's user-adjustable base (16sp at the default "Medium" setting -
        // see Commons' getTextSize()/bigger_text_size). These ratios land the spec's exact
        // 19/15/13px name/preview/timestamp sizes at that default, and keep scaling
        // proportionally at other font-size settings.
        private const val NAME_SIZE_RATIO = 19f / 16f
        private const val PREVIEW_SIZE_RATIO = 15f / 16f
        private const val TIMESTAMP_SIZE_RATIO = 13f / 16f
    }
}
