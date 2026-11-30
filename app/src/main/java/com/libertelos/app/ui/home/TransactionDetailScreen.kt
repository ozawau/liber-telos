package com.libertelos.app.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.libertelos.app.data.TransactionWithDetails
import com.libertelos.app.data.TxnType
import com.libertelos.app.ui.components.formatYuanPlain
import com.libertelos.app.ui.theme.AmberOut
import com.libertelos.app.ui.theme.ReimburseAmber
import com.libertelos.app.ui.theme.SeaIn
import com.libertelos.app.ui.theme.TransferBlue
import com.libertelos.app.util.LocationHelper
import com.libertelos.app.viewmodel.LedgerViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionDetailScreen(
    viewModel: LedgerViewModel,
    transactionId: Long,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onOpenTransaction: (Long) -> Unit = {}
) {
    val context = LocalContext.current
    var details by remember { mutableStateOf<TransactionWithDetails?>(null) }
    var locationLabel by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(transactionId) {
        details = viewModel.loadTransactionDetails(transactionId)
    }
    LaunchedEffect(details?.transaction?.id, details?.transaction?.locationAddress) {
        val txn = details?.transaction ?: return@LaunchedEffect
        when {
            txn.locationAddress.isNotBlank() -> locationLabel = txn.locationAddress
            txn.latitude != null && txn.longitude != null -> {
                locationLabel = "解析地址中…"
                val address = LocationHelper.reverseGeocode(
                    context,
                    txn.latitude,
                    txn.longitude
                )
                if (!address.isNullOrBlank()) {
                    locationLabel = address
                    viewModel.persistLocationAddress(txn.id, address)
                } else {
                    locationLabel = String.format(
                        Locale.CHINA,
                        "%.5f, %.5f",
                        txn.latitude,
                        txn.longitude
                    )
                }
            }
            else -> locationLabel = null
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("账目详情") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Default.Edit, contentDescription = "编辑")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { padding ->
        val item = details
        if (item == null) {
            Spacer(Modifier.padding(padding))
            return@Scaffold
        }
        val txn = item.transaction
        val timeFmt = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA) }
        val amountColor = when (txn.type) {
            TxnType.EXPENSE -> AmberOut
            TxnType.INCOME -> SeaIn
            TxnType.TRANSFER -> TransferBlue
            TxnType.REIMBURSEMENT -> ReimburseAmber
            TxnType.BALANCE_ADJUSTMENT -> Color(0xFF8A94A6)
        }
        val amountPrefix = when (txn.type) {
            TxnType.EXPENSE -> "-"
            TxnType.INCOME, TxnType.REIMBURSEMENT -> "+"
            TxnType.TRANSFER, TxnType.BALANCE_ADJUSTMENT -> ""
        }
        val title = when (txn.type) {
            TxnType.TRANSFER -> {
                val from = item.fromAccount?.name ?: "账户"
                val to = item.toAccount?.name ?: "账户"
                "$from → $to"
            }
            TxnType.REIMBURSEMENT -> {
                val linked = item.linkedExpense
                val leaf = linked?.category?.name
                val parent = linked?.parentCategory?.name
                val target = when {
                    leaf != null && parent != null -> "$parent · $leaf"
                    leaf != null -> leaf
                    else -> "支出"
                }
                "报销 · $target"
            }
            TxnType.BALANCE_ADJUSTMENT ->
                txn.note.ifBlank { "余额变更" }
            else -> {
                val leaf = item.category?.name
                val parent = item.parentCategory?.name
                when {
                    leaf != null && parent != null -> "$parent · $leaf"
                    leaf != null -> leaf
                    else -> "未分类"
                }
            }
        }
        val reimbursementStatus = when {
            item.isFullyReimbursed -> "已报销"
            item.isPartiallyReimbursed -> "部分报销"
            else -> null
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(20.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = when (txn.type) {
                            TxnType.EXPENSE -> "支出"
                            TxnType.INCOME -> "收入"
                            TxnType.TRANSFER -> "转账"
                            TxnType.REIMBURSEMENT -> "报销"
                            TxnType.BALANCE_ADJUSTMENT -> "余额变更"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (reimbursementStatus != null) {
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = reimbursementStatus,
                            style = MaterialTheme.typography.labelSmall,
                            color = ReimburseAmber,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(ReimburseAmber.copy(alpha = 0.12f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = amountPrefix + formatYuanPlain(txn.amountCents).removePrefix("¥"),
                    style = MaterialTheme.typography.displayLarge,
                    color = amountColor,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(8.dp))
                Text(title, style = MaterialTheme.typography.titleLarge)
                if (txn.type == TxnType.EXPENSE && item.reimbursedCents > 0) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "已报销 ${formatYuanPlain(item.reimbursedCents)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ReimburseAmber
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            DetailCard {
                DetailRow("发生时间", timeFmt.format(Date(txn.occurredAt)))
                when (txn.type) {
                    TxnType.TRANSFER -> {
                        DetailRow("转出账户", item.fromAccount?.name ?: "—")
                        DetailRow("转入账户", item.toAccount?.name ?: "—")
                    }
                    TxnType.REIMBURSEMENT -> {
                        DetailRow("到账账户", item.account?.name ?: "—")
                        val linked = item.linkedExpense
                        val linkedTitle = when {
                            linked?.parentCategory != null && linked.category != null ->
                                "${linked.parentCategory.name} · ${linked.category.name}"
                            linked?.category != null -> linked.category.name
                            else -> "—"
                        }
                        val linkedAmount = linked?.transaction?.amountCents?.let {
                            formatYuanPlain(it)
                        }
                        val linkedValue = if (linkedAmount != null && linkedTitle != "—") {
                            "$linkedTitle · $linkedAmount"
                        } else {
                            linkedTitle
                        }
                        DetailRow(
                            label = "原支出",
                            value = linkedValue,
                            onClick = linked?.transaction?.id?.let { id ->
                                { onOpenTransaction(id) }
                            }
                        )
                    }
                    TxnType.BALANCE_ADJUSTMENT -> {
                        DetailRow("账户", item.account?.name ?: "—")
                        DetailRow("说明", "不计入收入/支出")
                    }
                    else -> {
                        DetailRow("分类", title)
                        DetailRow("账户", item.account?.name ?: "—")
                    }
                }
                DetailRow("备注", txn.note.ifBlank { "—" })
                DetailRow("创建时间", timeFmt.format(Date(txn.createdAt)))
                DetailRow("修改时间", timeFmt.format(Date(txn.updatedAt)))
                locationLabel?.let { DetailRow("位置", it) }
            }

            if (txn.type == TxnType.EXPENSE && item.linkedReimbursements.isNotEmpty()) {
                Spacer(Modifier.height(16.dp))
                DetailCard {
                    Text(
                        text = "报销记录",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(4.dp))
                    item.linkedReimbursements.forEach { reimbursement ->
                        val rTxn = reimbursement.transaction
                        val accountName = reimbursement.account?.name ?: "账户"
                        DetailLinkRow(
                            title = "报销 · $accountName",
                            subtitle = timeFmt.format(Date(rTxn.occurredAt)),
                            amount = "+" + formatYuanPlain(rTxn.amountCents).removePrefix("¥"),
                            onClick = { onOpenTransaction(rTxn.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailCard(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(16.dp)
    ) {
        content()
    }
}

@Composable
private fun DetailRow(
    label: String,
    value: String,
    onClick: (() -> Unit)? = null
) {
    val clickable = onClick != null
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onClick)
                } else {
                    Modifier
                }
            )
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.bodyLarge,
                color = if (clickable) ReimburseAmber else MaterialTheme.colorScheme.onSurface,
                fontWeight = if (clickable) FontWeight.Medium else FontWeight.Normal
            )
        }
        if (clickable) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "查看",
                tint = ReimburseAmber,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun DetailLinkRow(
    title: String,
    subtitle: String,
    amount: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = amount,
            style = MaterialTheme.typography.titleMedium,
            color = ReimburseAmber,
            fontWeight = FontWeight.Medium
        )
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = "查看",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp)
        )
    }
}
