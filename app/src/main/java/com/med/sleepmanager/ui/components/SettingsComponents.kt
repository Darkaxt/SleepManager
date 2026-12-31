package com.med.sleepmanager.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.med.sleepmanager.R
import com.med.sleepmanager.ui.controller.focusRing
import com.med.sleepmanager.ui.controller.readable
import com.med.sleepmanager.ui.controller.returnTarget
import com.med.sleepmanager.ui.feedbackClick

/** Anything the user has to look at is orange, on every page and in both themes. */
internal val ProblemColor = Color(0xFFFFDDB3)
internal val OnProblemColor = Color(0xFF2E1800)

@Composable
internal fun problemButtonColors() =
    ButtonDefaults.buttonColors(containerColor = OnProblemColor, contentColor = Color.White)

@Composable
internal fun SettingsCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = CardShape,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        )
    ) {
        Column(content = content)
    }
}

/** Says why there is nothing to show yet. */
@Composable
internal fun InfoCard(title: String, text: String) {
    SettingsCard(Modifier.readable(CardShape)) {
        Column(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** A problem, on a card that leads to where it is solved. */
@Composable
internal fun AttentionCard(
    title: String,
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    returnKey: String = title
) {
    Row(
        modifier = modifier
            .returnTarget(returnKey)
            .fillMaxWidth()
            .focusRing(CardShape, separated = true)
            .clip(CardShape)
            .background(ProblemColor)
            .clickable(role = Role.Button, onClick = feedbackClick(onClick))
            .heightIn(min = 64.dp)
            .padding(horizontal = 18.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(
            painterResource(R.drawable.ic_attention),
            contentDescription = null,
            modifier = Modifier.size(24.dp),
            tint = OnProblemColor
        )
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = OnProblemColor
            )
            Text(text, style = MaterialTheme.typography.labelLarge, color = OnProblemColor)
        }
        Icon(
            painterResource(R.drawable.ic_chevron),
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = OnProblemColor
        )
    }
}
