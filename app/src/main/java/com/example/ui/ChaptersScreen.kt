package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.GameProgress
import com.example.story.StoryAct
import com.example.story.StoryScript
import com.example.ui.theme.AbyssDark
import com.example.ui.theme.AshSurface
import com.example.ui.theme.EmberAmber
import com.example.ui.theme.EyeGlowWhite
import com.example.ui.theme.FogMist
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.PaleAsh
import com.example.ui.theme.VoidBlack

@Composable
fun ChaptersScreen(
    viewModel: AshveilViewModel,
    onBack: () -> Unit,
    onPlayChapter: (chapter: Int, playCutscene: Boolean) -> Unit
) {
    val progressState by viewModel.progressState.collectAsStateWithLifecycle()
    val stats by viewModel.chapterStats.collectAsStateWithLifecycle()
    val progress = (progressState as? ProgressUiState.Success)?.progress ?: GameProgress()
    val highest = progress.highestUnlockedChapter.toInt().coerceIn(1, 20)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack)
            .safeDrawingPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("chapters_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back to Home",
                    tint = EyeGlowWhite
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = "TWENTY THRESHOLDS",
                    style = MaterialTheme.typography.headlineMedium,
                    color = EyeGlowWhite
                )
                Text(
                    text = "${progress.completedChapters.size}/20 survived  •  ${progress.totalShardsCollected}/20 memory shards",
                    style = MaterialTheme.typography.bodyMedium,
                    color = FogMist
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StoryAct.entries.forEach { act ->
                item(key = "act_${act.number}") {
                    Column(modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)) {
                        Text(
                            text = act.title.uppercase(),
                            style = MaterialTheme.typography.titleLarge,
                            color = EyeGlowWhite
                        )
                        Text(
                            text = act.subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = FogMist
                        )
                    }
                }

                val actChapters = StoryScript.chapters.filter { it.act == act }
                items(actChapters, key = { it.number }) { ch ->
                    val unlocked = ch.number <= highest
                    val stat = stats[ch.number]
                    val completed = stat?.completed == true || progress.completedChapters.contains(ch.number.toLong())

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (unlocked) AshSurface else AbyssDark)
                            .border(
                                width = 1.dp,
                                color = if (unlocked) HairlineBorder else HairlineBorder.copy(alpha = 0.4f),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable(enabled = unlocked) {
                                viewModel.selectChapter(ch.number)
                                onPlayChapter(ch.number, ch.hasCutscene)
                            }
                            .padding(16.dp)
                            .testTag("chapter_card_${ch.number}"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(VoidBlack)
                                .border(1.dp, HairlineBorder, RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = ch.number.toString().padStart(2, '0'),
                                style = MaterialTheme.typography.titleLarge,
                                color = if (unlocked) EyeGlowWhite else FogMist.copy(alpha = 0.45f)
                            )
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = ch.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (unlocked) EyeGlowWhite else FogMist.copy(alpha = 0.5f)
                                )
                                if (ch.hasCutscene) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Icon(
                                        imageVector = Icons.Outlined.AutoStories,
                                        contentDescription = "Story Cutscene",
                                        tint = EmberAmber,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            val meta = when {
                                !unlocked -> "Locked — clear Chapter ${ch.number - 1} to enter"
                                stat != null && stat.bestTimeMs > 0L ->
                                    "Best ${(stat.bestTimeMs / 1000f).let { String.format("%.1fs", it) }}  •  ${stat.deaths} deaths"
                                else -> ch.openingWhisper
                            }
                            Text(
                                text = meta,
                                style = MaterialTheme.typography.bodyMedium,
                                color = FogMist,
                                maxLines = 2
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        val shardFound = stat?.shardCollected == true
                        Icon(
                            imageVector = if (shardFound) Icons.Filled.AutoAwesome else Icons.Outlined.AutoAwesome,
                            contentDescription = if (shardFound) "Memory Shard collected" else "Memory Shard uncollected",
                            tint = if (shardFound) EyeGlowWhite else FogMist.copy(alpha = 0.28f),
                            modifier = Modifier.size(18.dp)
                        )

                        Spacer(modifier = Modifier.width(10.dp))

                        when {
                            !unlocked -> Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = "Locked",
                                tint = FogMist.copy(alpha = 0.45f),
                                modifier = Modifier.size(22.dp)
                            )
                            completed -> Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = "Completed",
                                tint = EyeGlowWhite,
                                modifier = Modifier.size(22.dp)
                            )
                            else -> Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = "Play Chapter ${ch.number}",
                                tint = PaleAsh,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
