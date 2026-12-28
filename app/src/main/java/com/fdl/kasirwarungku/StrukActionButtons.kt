package com.fdl.kasirwarungku

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

@Composable
fun StrukActionButtons(
    onPrintClick: () -> Unit,
    onSaveDebtClick: () -> Unit,
    onShareWaClick: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Button(
            onClick = onPrintClick,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(R.string.yes_print))
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onSaveDebtClick,
                modifier = Modifier.weight(1f)
            ) {
                Text(stringResource(R.string.save_as_debt))
            }
            OutlinedButton(
                onClick = onShareWaClick,
                modifier = Modifier.weight(1f)
            ) {
                Text(stringResource(R.string.share_wa))
            }
        }

        TextButton(
            onClick = onDismiss,
            modifier = Modifier.align(Alignment.End)
        ) {
            Text(stringResource(R.string.cancel))
        }
    }
}
