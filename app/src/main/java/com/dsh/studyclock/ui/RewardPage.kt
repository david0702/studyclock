package com.dsh.studyclock.ui

import android.widget.Toast
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dsh.studyclock.data.AchievementState
import com.dsh.studyclock.data.ChestState
import com.dsh.studyclock.data.QuestState
import com.dsh.studyclock.data.RewardCatalog
import com.dsh.studyclock.data.RewardSnapshot
import com.dsh.studyclock.data.ShopItem
import com.dsh.studyclock.data.ShopOrder
import java.util.Locale

/**
 * 奖励中心（单层纵向滚动信息流，无嵌套双层 Tab）：
 *  1. 等级与连胜战力卡（XP 进度条 + 连胜火焰倍率 + 伴侣 + 金币/道具速览）
 *  2. 启程礼包（首次未领）
 *  3. 今日三连宝箱 + 周冲刺钻石箱
 *  4. 今日动态小任务
 *  5. 书桌盲盒扭蛋机（保底进度条 + 图鉴横滑 + 全部图鉴弹窗）
 *  6. 道具与现实奖励兑换商店（双倍卡 / 冻结卡 / 待兑现券包 / 自定义兑换券 CRUD）
 *  7. 成就徽章墙（待领取优先，默认折叠防过长）
 */
@Composable
fun RewardPage(state: AppState) {
    val snap = state.rewardSnapshot ?: return
    val scheme = MaterialTheme.colorScheme
    val context = LocalContext.current

    var showGallerySheet by remember { mutableStateOf(false) }
    var expandAchievements by remember { mutableStateOf(false) }
    var addingShopItem by remember { mutableStateOf(false) }
    var editingShopItem by remember { mutableStateOf<ShopItem?>(null) }
    var deletingShopItem by remember { mutableStateOf<ShopItem?>(null) }

    val sortedAchievements = remember(snap.achievements) {
        snap.achievements.sortedWith(
            compareByDescending<AchievementState> { it.unlocked && !it.claimed }
                .thenByDescending { it.unlocked }
                .thenByDescending { it.progress }
        )
    }
    val visibleAchievements = if (expandAchievements) sortedAchievements else sortedAchievements.take(6)
    val unlockedAchCount = snap.achievements.count { it.unlocked }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // 标题行
        item(key = "header") {
            Row(
                Modifier.fillMaxWidth().padding(top = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "奖励中心",
                        style = MaterialTheme.typography.titleMedium,
                        color = scheme.onSurfaceVariant,
                    )
                    Text(
                        "有效专注自动累积，改短或删除同步修正",
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant.copy(alpha = 0.7f),
                    )
                }
                if (snap.unclaimedCount > 0) {
                    Surface(
                        color = scheme.primaryContainer,
                        shape = RoundedCornerShape(50),
                    ) {
                        Text(
                            "${snap.unclaimedCount} 项待领",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = scheme.onPrimaryContainer,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }

        // 1. Hero 战力与连胜卡
        item(key = "hero") {
            HeroStatusCard(snap = snap, onOpenGallery = { showGallerySheet = true })
        }

        // 2. 新手启程礼包（未领取才显示）
        if (!snap.starterClaimed) {
            item(key = "starter") {
                Surface(
                    onClick = { state.claimStarterGift() },
                    color = RewardColors.goldContainer(),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        GiftBoxGlyph(size = 42.dp, boxColor = scheme.primary, ribbonColor = RewardColors.gold())
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                "启程见面礼",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = RewardColors.gold(),
                            )
                            Text(
                                "领取 ${RewardCatalog.STARTER_COINS} 学习币 + 1 张免费扭蛋券，立刻试抽盲盒",
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurface.copy(alpha = 0.85f),
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(onClick = { state.claimStarterGift() }) {
                            Text("领取", maxLines = 1)
                        }
                    }
                }
            }
        }

        // 3. 每日宝箱 + 周冲刺钻石箱
        item(key = "chests") {
            ChestSection(
                dailyChests = snap.dailyChests,
                weeklyChest = snap.weeklyChest,
                onClaim = { chest -> state.claimChest(chest) },
            )
        }

        // 4. 今日小任务
        item(key = "quests") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "今日小任务",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.onSurface,
                )
                snap.dailyQuests.forEach { quest ->
                    QuestCard(quest = quest, onClaim = { state.claimQuest(quest) })
                }
            }
        }

        // 5. 书桌盲盒扭蛋机
        item(key = "gacha") {
            GachaSection(
                snap = snap,
                onPull = {
                    val res = state.pullGacha()
                    if (res == null) {
                        Toast.makeText(context, "学习币不足（单抽需 ${RewardCatalog.GACHA_COST} 币）", Toast.LENGTH_SHORT).show()
                    }
                },
                onOpenGallery = { showGallerySheet = true },
            )
        }

        // 6. 功能道具卡
        item(key = "items") {
            SystemCardsSection(
                snap = snap,
                onBuyDouble = {
                    if (state.buyDoubleCard()) {
                        Toast.makeText(context, "已购入双倍结算卡", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, "学习币不足（需 ${RewardCatalog.DOUBLE_CARD_COST} 币）", Toast.LENGTH_SHORT).show()
                    }
                },
                onToggleArmDouble = {
                    val armed = state.toggleArmDoubleCard()
                    Toast.makeText(
                        context,
                        if (armed) "已就绪：下一段满 10 分钟享双倍" else "已取消启用双倍卡",
                        Toast.LENGTH_SHORT,
                    ).show()
                },
                onBuyFreeze = {
                    if (state.buyFreezeCard()) {
                        Toast.makeText(context, "已购入连胜冻结卡（断学一天自动保火焰）", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, "学习币不足（需 ${RewardCatalog.FREEZE_CARD_COST} 币）", Toast.LENGTH_SHORT).show()
                    }
                },
            )
        }

        // 7. 待兑现券包
        if (snap.pendingOrders.isNotEmpty()) {
            item(key = "pending_orders") {
                PendingOrdersSection(
                    orders = snap.pendingOrders,
                    onUse = { order ->
                        state.markOrderUsed(order.id)
                        Toast.makeText(context, "已核销「${order.name}」，好好享受", Toast.LENGTH_SHORT).show()
                    },
                    onRefund = { order ->
                        state.refundPendingOrder(order.id)
                        Toast.makeText(context, "已撤销并退回 ${order.cost} 学习币", Toast.LENGTH_SHORT).show()
                    },
                )
            }
        }

        // 8. 自定义现实奖励兑换商店
        item(key = "shop_header") {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "现实奖励兑换",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = { addingShopItem = true }) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("新增奖励", maxLines = 1)
                }
            }
        }

        items(snap.shopItems, key = { "shop_${it.id}" }) { item ->
            ShopItemRow(
                item = item,
                balance = snap.coinBalance,
                onRedeem = {
                    if (state.redeemShopItem(item)) {
                        Toast.makeText(context, "兑换成功，已放进上方「待兑现」", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, "还差 ${item.cost - snap.coinBalance} 学习币", Toast.LENGTH_SHORT).show()
                    }
                },
                onEdit = { editingShopItem = item },
                onDelete = { deletingShopItem = item },
            )
        }

        // 9. 成就徽章墙
        item(key = "ach_header") {
            Row(
                Modifier.fillMaxWidth().padding(top = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "成就徽章",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    "已解锁 $unlockedAchCount / ${snap.achievements.size}",
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.onSurfaceVariant,
                )
            }
        }

        items(visibleAchievements, key = { "ach_${it.id}" }) { ach ->
            AchievementRow(ach = ach, onClaim = { state.claimAchievement(ach) })
        }

        if (sortedAchievements.size > 6) {
            item(key = "ach_toggle") {
                OutlinedButton(
                    onClick = { expandAchievements = !expandAchievements },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(if (expandAchievements) "收起部分成就" else "展开全部 ${sortedAchievements.size} 项成就")
                }
            }
        }

        item(key = "bottom_spacer") {
            Spacer(Modifier.height(12.dp))
        }
    }

    if (showGallerySheet) {
        CollectibleGallerySheet(
            snap = snap,
            onEquip = { id ->
                state.equipCollectible(id)
                Toast.makeText(context, "已更换桌面伴侣", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { showGallerySheet = false },
        )
    }

    if (addingShopItem) {
        ShopItemDialog(
            title = "新增现实奖励",
            initialName = "",
            initialCost = 100,
            initialIcon = "gift",
            confirmLabel = "添加",
            onConfirm = { name, cost, icon ->
                state.addShopItem(name, cost, icon)
                addingShopItem = false
            },
            onDismiss = { addingShopItem = false },
        )
    }

    editingShopItem?.let { item ->
        ShopItemDialog(
            title = "编辑奖励",
            initialName = item.name,
            initialCost = item.cost,
            initialIcon = item.emoji,
            confirmLabel = "保存",
            onConfirm = { name, cost, icon ->
                state.updateShopItem(item.id, name, cost, icon)
                editingShopItem = null
            },
            onDismiss = { editingShopItem = null },
        )
    }

    deletingShopItem?.let { item ->
        AlertDialog(
            onDismissRequest = { deletingShopItem = null },
            title = { Text("删除「${item.name}」？") },
            text = { Text("已兑换的待兑现券不受影响。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        state.archiveShopItem(item.id)
                        deletingShopItem = null
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = scheme.error),
                ) { Text("删除") }
            },
            dismissButton = {
                TextButton(onClick = { deletingShopItem = null }) { Text("取消") }
            },
        )
    }
}

@Composable
private fun HeroStatusCard(snap: RewardSnapshot, onOpenGallery: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val animProgress by animateFloatAsState(
        targetValue = snap.level.progress,
        animationSpec = tween(550),
        label = "xpProgress",
    )
    val multText = String.format(Locale.ROOT, "%.2f", snap.streak.multiplier)
        .trimEnd('0').trimEnd('.')

    Surface(
        color = scheme.primaryContainer.copy(alpha = 0.55f),
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(scheme.surface.copy(alpha = 0.8f))
                        .clickable(onClick = onOpenGallery),
                    contentAlignment = Alignment.Center,
                ) {
                    val eq = snap.equippedDef
                    if (eq != null) {
                        CollectibleArt(eq.id, eq.rarity, size = 40.dp)
                    } else {
                        GiftBoxGlyph(size = 36.dp, boxColor = scheme.primary, ribbonColor = RewardColors.gold())
                    }
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Lv.${snap.level.level}",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = scheme.onPrimaryContainer,
                        )
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            color = scheme.surface.copy(alpha = 0.72f),
                            shape = RoundedCornerShape(50),
                        ) {
                            Text(
                                snap.level.title,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = scheme.primary,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp),
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { animProgress },
                        modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(50)),
                        color = scheme.primary,
                        trackColor = scheme.surface.copy(alpha = 0.55f),
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        "总计 ${snap.totalXp} XP  |  升级还差 ${snap.level.xpToNext} XP",
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onPrimaryContainer.copy(alpha = 0.8f),
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    color = scheme.surface.copy(alpha = 0.78f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Row(
                        Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CoinGlyph(size = 18.dp)
                        Spacer(Modifier.width(6.dp))
                        Column {
                            Text(
                                "${snap.coinBalance}",
                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = FontFamily.Monospace),
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                            )
                            Text("学习币", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant, maxLines = 1)
                        }
                    }
                }
                Surface(
                    color = if (snap.streak.todayLit) RewardColors.flameContainer() else scheme.surface.copy(alpha = 0.78f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Row(
                        Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FlameGlyph(size = 18.dp, lit = snap.streak.todayLit)
                        Spacer(Modifier.width(6.dp))
                        Column {
                            Text(
                                "${snap.streak.current} 天",
                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = FontFamily.Monospace),
                                fontWeight = FontWeight.Bold,
                                color = if (snap.streak.todayLit) RewardColors.flame() else scheme.onSurface,
                                maxLines = 1,
                            )
                            Text(
                                if (snap.streak.multiplier > 1.0) "加成 ${multText}×" else "满15分点亮",
                                style = MaterialTheme.typography.labelSmall,
                                color = scheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }
                }
                Surface(
                    color = scheme.surface.copy(alpha = 0.78f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(0.85f),
                ) {
                    Row(
                        Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TicketGlyph(size = 18.dp, tint = RewardColors.rarityAccent(com.dsh.studyclock.data.Rarity.SR))
                        Spacer(Modifier.width(6.dp))
                        Column {
                            Text(
                                "${snap.gachaTickets}",
                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = FontFamily.Monospace),
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                            )
                            Text("扭蛋券", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChestSection(
    dailyChests: List<ChestState>,
    weeklyChest: ChestState,
    onClaim: (ChestState) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        color = RewardColors.cardSurface(),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "里程碑宝箱",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    "今日 ${dailyChests.first().currentMin} 分 | 本周 ${weeklyChest.currentMin} 分",
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                (dailyChests + weeklyChest).forEach { chest ->
                    val canOpen = chest.unlocked && !chest.claimed
                    Surface(
                        onClick = { if (canOpen) onClaim(chest) },
                        enabled = canOpen,
                        color = when {
                            canOpen -> RewardColors.goldContainer()
                            chest.claimed -> scheme.surface.copy(alpha = 0.45f)
                            else -> scheme.surface.copy(alpha = 0.72f)
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Column(
                            Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            ChestGlyph(
                                size = 34.dp,
                                tier = chest.tier,
                                unlocked = chest.unlocked,
                                claimed = chest.claimed,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                chest.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (canOpen) RewardColors.gold() else scheme.onSurface,
                                maxLines = 1,
                            )
                            Text(
                                when {
                                    chest.claimed -> "已拆"
                                    chest.unlocked -> "点击拆箱"
                                    chest.tier == 4 -> "${chest.targetMin / 60}h"
                                    else -> "${chest.targetMin}分"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = when {
                                    canOpen -> RewardColors.gold()
                                    else -> scheme.onSurfaceVariant.copy(alpha = 0.75f)
                                },
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuestCard(quest: QuestState, onClaim: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        color = if (quest.completed && !quest.claimed) scheme.primaryContainer.copy(alpha = 0.5f)
        else RewardColors.cardSurface(),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        quest.title,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.width(8.dp))
                    CoinGlyph(size = 13.dp)
                    Spacer(Modifier.width(3.dp))
                    Text(
                        "+${quest.rewardCoins}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                        color = RewardColors.gold(),
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    quest.desc,
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LinearProgressIndicator(
                        progress = { quest.progress },
                        modifier = Modifier.weight(1f).height(5.dp).clip(RoundedCornerShape(50)),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "${quest.current}/${quest.target}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                        color = scheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            when {
                quest.claimed -> Text(
                    "已领",
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.onSurfaceVariant.copy(alpha = 0.65f),
                )
                quest.completed -> Button(onClick = onClaim) {
                    Text("领取", maxLines = 1)
                }
                else -> Text(
                    "进行中",
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant.copy(alpha = 0.65f),
                )
            }
        }
    }
}

@Composable
private fun GachaSection(
    snap: RewardSnapshot,
    onPull: () -> Unit,
    onOpenGallery: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val canPull = snap.gachaTickets > 0 || snap.coinBalance >= RewardCatalog.GACHA_COST
    val srLeft = RewardCatalog.SR_PITY_LIMIT - snap.pitySr
    val ssrLeft = RewardCatalog.SSR_PITY_LIMIT - snap.pitySsr

    Surface(
        color = RewardColors.cardSurface(),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "书桌盲盒",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onOpenGallery) {
                    Text("图鉴 ${snap.collectibles.size}/${RewardCatalog.COLLECTIBLES.size}", maxLines = 1)
                }
            }

            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GiftBoxGlyph(size = 64.dp, boxColor = scheme.primary, ribbonColor = RewardColors.gold())
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "20 件书桌小物，重复自动升星并返币",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "距 SR 保底 $srLeft 抽  |  距 SSR 保底 $ssrLeft 抽",
                        style = MaterialTheme.typography.labelSmall,
                        color = RewardColors.rarityAccent(com.dsh.studyclock.data.Rarity.SR),
                        fontWeight = FontWeight.Medium,
                    )
                    Spacer(Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { (snap.pitySsr.toFloat() / RewardCatalog.SSR_PITY_LIMIT).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(50)),
                        color = RewardColors.rarityAccent(com.dsh.studyclock.data.Rarity.SSR),
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            Button(
                onClick = onPull,
                enabled = canPull,
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                if (snap.gachaTickets > 0) {
                    TicketGlyph(size = 18.dp, tint = scheme.onPrimary)
                    Spacer(Modifier.width(8.dp))
                    Text("用扭蛋券抽 1 次（剩 ${snap.gachaTickets} 张）", maxLines = 1)
                } else {
                    CoinGlyph(size = 16.dp, tint = if (canPull) RewardColors.goldContainer() else scheme.onSurfaceVariant)
                    Spacer(Modifier.width(8.dp))
                    Text("抽 1 次（${RewardCatalog.GACHA_COST} 学习币）", maxLines = 1)
                }
            }

            if (snap.collectibles.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(snap.collectibles.take(8), key = { it.def.id }) { oc ->
                        Surface(
                            onClick = onOpenGallery,
                            color = RewardColors.raritySurface(oc.def.rarity),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Column(
                                Modifier.width(66.dp).padding(vertical = 8.dp, horizontal = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                CollectibleArt(oc.def.id, oc.def.rarity, size = 34.dp)
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    oc.def.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SystemCardsSection(
    snap: RewardSnapshot,
    onBuyDouble: () -> Unit,
    onToggleArmDouble: () -> Unit,
    onBuyFreeze: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Surface(
            color = if (snap.doubleArmed) RewardColors.goldContainer() else RewardColors.cardSurface(),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.weight(1f),
        ) {
            Column(Modifier.padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BoltGlyph(size = 18.dp, tint = RewardColors.gold())
                    Spacer(Modifier.width(6.dp))
                    Text("双倍结算卡", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    "库存 ${snap.doubleCards} 张 | 满10分翻倍",
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (snap.doubleCards > 0) {
                        FilledTonalButton(
                            onClick = onToggleArmDouble,
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = if (snap.doubleArmed) scheme.surface else scheme.secondaryContainer,
                                contentColor = if (snap.doubleArmed) RewardColors.gold() else scheme.onSecondaryContainer,
                            ),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                            modifier = Modifier.weight(1f).height(36.dp),
                        ) {
                            Text(if (snap.doubleArmed) "已启用" else "启用", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    OutlinedButton(
                        onClick = onBuyDouble,
                        enabled = snap.coinBalance >= RewardCatalog.DOUBLE_CARD_COST,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        modifier = Modifier.weight(1f).height(36.dp),
                    ) {
                        Text("${RewardCatalog.DOUBLE_CARD_COST}币", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
        Surface(
            color = RewardColors.cardSurface(),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.weight(1f),
        ) {
            Column(Modifier.padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ShieldGlyph(size = 18.dp, tint = RewardColors.rarityAccent(com.dsh.studyclock.data.Rarity.R))
                    Spacer(Modifier.width(6.dp))
                    Text("连胜冻结卡", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    "库存 ${snap.freezeCards} 张 | 自动保火焰",
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                )
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onBuyFreeze,
                    enabled = snap.coinBalance >= RewardCatalog.FREEZE_CARD_COST,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    modifier = Modifier.fillMaxWidth().height(36.dp),
                ) {
                    Text("购入 (${RewardCatalog.FREEZE_CARD_COST} 币)", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun PendingOrdersSection(
    orders: List<ShopOrder>,
    onUse: (ShopOrder) -> Unit,
    onRefund: (ShopOrder) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        color = scheme.secondaryContainer.copy(alpha = 0.55f),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                "待兑现券包（${orders.size}）",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = scheme.onSecondaryContainer,
            )
            orders.forEach { order ->
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SemanticBadgeGlyph(order.emoji, size = 20.dp, tint = scheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text(order.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        Text("花费 ${order.cost} 币", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                    }
                    TextButton(onClick = { onRefund(order) }) { Text("退币", maxLines = 1) }
                    FilledTonalButton(onClick = { onUse(order) }) { Text("核销", maxLines = 1) }
                }
            }
        }
    }
}

@Composable
private fun ShopItemRow(
    item: ShopItem,
    balance: Int,
    onRedeem: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    var menuOpen by remember { mutableStateOf(false) }
    val affordable = balance >= item.cost

    Surface(
        color = RewardColors.cardSurface(),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(scheme.surface),
                contentAlignment = Alignment.Center,
            ) {
                SemanticBadgeGlyph(item.emoji, size = 22.dp, tint = scheme.primary)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(item.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CoinGlyph(size = 13.dp)
                    Spacer(Modifier.width(4.dp))
                    Text(
                        "${item.cost} 学习币",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                        color = if (affordable) RewardColors.gold() else scheme.onSurfaceVariant,
                    )
                }
            }
            FilledTonalButton(
                onClick = onRedeem,
                enabled = affordable,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                modifier = Modifier.height(38.dp),
            ) {
                Text("兑换", maxLines = 1)
            }
            Box {
                IconButton(onClick = { menuOpen = true }) {
                    Icon(Icons.Filled.MoreVert, contentDescription = "更多", tint = scheme.onSurfaceVariant)
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(text = { Text("编辑") }, onClick = { menuOpen = false; onEdit() })
                    DropdownMenuItem(text = { Text("删除") }, onClick = { menuOpen = false; onDelete() })
                }
            }
        }
    }
}

@Composable
private fun AchievementRow(ach: AchievementState, onClaim: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val ready = ach.unlocked && !ach.claimed
    Surface(
        color = if (ready) RewardColors.goldContainer() else RewardColors.cardSurface(),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            ready -> scheme.surface.copy(alpha = 0.85f)
                            ach.unlocked -> scheme.primaryContainer
                            else -> scheme.surfaceVariant
                        }
                    ),
                contentAlignment = Alignment.Center,
            ) {
                SemanticBadgeGlyph(
                    key = ach.symbol,
                    size = 20.dp,
                    tint = when {
                        ready -> RewardColors.gold()
                        ach.unlocked -> scheme.primary
                        else -> scheme.onSurfaceVariant.copy(alpha = 0.45f)
                    },
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(ach.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                Text(ach.desc, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                if (!ach.unlocked) {
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LinearProgressIndicator(
                            progress = { ach.progress },
                            modifier = Modifier.weight(1f).height(4.dp).clip(RoundedCornerShape(50)),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "${ach.current}/${ach.target}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                            color = scheme.onSurfaceVariant,
                        )
                    }
                } else {
                    Text(
                        "奖励 ${ach.rewardCoins} 币 + ${ach.rewardXp} XP",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (ready) scheme.onTertiaryContainer else RewardColors.gold(),
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            when {
                ready -> Button(onClick = onClaim) { Text("领奖", maxLines = 1) }
                ach.claimed -> Text("已领", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant.copy(alpha = 0.6f))
                else -> Text("未达成", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant.copy(alpha = 0.55f))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CollectibleGallerySheet(
    snap: RewardSnapshot,
    onEquip: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scheme = MaterialTheme.colorScheme
    val ownedMap = remember(snap.collectibles) { snap.collectibles.associateBy { it.def.id } }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Text(
                "书桌图鉴（${ownedMap.size} / ${RewardCatalog.COLLECTIBLES.size}）",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                "点击已解锁的收藏可设为「桌面伴侣」，它会出现在计时页顶部陪你学习。",
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(14.dp))
            RewardCatalog.COLLECTIBLES.chunked(3).forEach { rowItems ->
                Row(
                    Modifier.fillMaxWidth().padding(bottom = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    rowItems.forEach { def ->
                        val owned = ownedMap[def.id]
                        val isEquipped = snap.equippedId == def.id
                        Surface(
                            onClick = { if (owned != null) onEquip(def.id) },
                            enabled = owned != null,
                            color = if (owned != null) RewardColors.raritySurface(def.rarity)
                            else RewardColors.cardSurface(),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Column(
                                Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                CollectibleArt(def.id, def.rarity, size = 44.dp, locked = owned == null)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = if (owned != null) def.name else "未解锁",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center,
                                )
                                Text(
                                    text = when {
                                        isEquipped -> "伴侣中"
                                        owned != null -> "${def.rarity.name} ${"★".repeat(owned.stars)}"
                                        else -> def.rarity.name
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isEquipped) scheme.primary else RewardColors.rarityAccent(def.rarity),
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                    repeat(3 - rowItems.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
            HorizontalDivider(Modifier.padding(vertical = 6.dp), color = scheme.outlineVariant.copy(alpha = 0.4f))
            Text(
                "累计抽盒 ${snap.totalPulls} 次  |  掉率：N 55% / R 28% / SR 13% / SSR 4%（10 抽保底 SR，40 抽保底 SSR）",
                style = MaterialTheme.typography.labelSmall,
                color = scheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ShopItemDialog(
    title: String,
    initialName: String,
    initialCost: Int,
    initialIcon: String,
    confirmLabel: String,
    onConfirm: (String, Int, String) -> Unit,
    onDismiss: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    var name by remember { mutableStateOf(initialName) }
    var costText by remember { mutableStateOf(initialCost.toString()) }
    var iconKey by remember { mutableStateOf(initialIcon) }
    val iconOptions = listOf(
        "gift" to "礼物",
        "coffee" to "饮品",
        "phone" to "手机",
        "game" to "游戏",
        "film" to "影音",
        "sleep" to "休息",
        "book" to "买书",
        "sparkle" to "自由",
    )
    val parsedCost = costText.toIntOrNull()?.coerceIn(10, 9999)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(24) },
                    label = { Text("奖励名称") },
                    placeholder = { Text("例如：点一份烧烤") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = costText,
                    onValueChange = { v -> costText = v.filter { it.isDigit() }.take(4) },
                    label = { Text("所需学习币（10–9999）") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("图标", style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    iconOptions.forEach { (key, label) ->
                        FilterChip(
                            selected = iconKey == key,
                            onClick = { iconKey = key },
                            leadingIcon = { SemanticBadgeGlyph(key, size = 16.dp, tint = scheme.primary) },
                            label = { Text(label, maxLines = 1) },
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank() && parsedCost != null,
                onClick = { onConfirm(name.trim(), parsedCost ?: 100, iconKey) },
            ) { Text(confirmLabel) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        },
    )
}
