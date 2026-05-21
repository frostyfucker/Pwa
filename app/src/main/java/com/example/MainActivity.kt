package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.ActionItem
import com.example.data.Meeting
import com.example.ui.BoardroomViewModel
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      MyApplicationTheme {
        Scaffold(
          modifier = Modifier
            .fillMaxSize()
            .testTag("main_scaffold"),
          containerColor = DeepSlateBg
        ) { innerPadding ->
          BoardroomDashboardScreen(
            modifier = Modifier.padding(innerPadding)
          )
        }
      }
    }
  }
}

@Composable
fun BoardroomDashboardScreen(
  modifier: Modifier = Modifier,
  viewModel: BoardroomViewModel = viewModel()
) {
  val meetings by viewModel.allMeetings.collectAsStateWithLifecycle()
  val selectedMeeting by viewModel.selectedMeeting.collectAsStateWithLifecycle()
  val selectedActionItems by viewModel.selectedActionItems.collectAsStateWithLifecycle()
  val isSimulating by viewModel.isSimulating.collectAsStateWithLifecycle()
  val errorMessage by viewModel.errorMessage.collectAsStateWithLifecycle()
  val usingMockFallback by viewModel.usingMockFallback.collectAsStateWithLifecycle()

  var selectedTab by remember { mutableStateOf(0) }
  var showCreateMeetingDialog by remember { mutableStateOf(false) }

  // Simple responsive layout check
  val configuration = LocalConfiguration.current
  val isWideScreen = configuration.screenWidthDp >= 600

  Row(
    modifier = modifier
      .fillMaxSize()
      .background(DeepSlateBg)
  ) {
    // Left side pane for wide layouts (Meeting quick switcher)
    if (isWideScreen && selectedTab != 2) {
      Box(
        modifier = Modifier
          .width(260.dp)
          .fillMaxHeight()
          .padding(12.dp)
      ) {
        Column {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(bottom = 12.dp)
          ) {
            Icon(
              imageVector = Icons.Default.List,
              contentDescription = "Index",
              tint = AccentCyan,
              modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "BOARD INDEX",
              fontSize = 12.sp,
              fontWeight = FontWeight.Bold,
              color = TextLightMedium,
              letterSpacing = 1.sp
            )
          }

          Button(
            onClick = { showCreateMeetingDialog = true },
            modifier = Modifier
              .fillMaxWidth()
              .testTag("side_convene_button"),
            colors = ButtonDefaults.buttonColors(containerColor = PremiumIndigo)
          ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("CONVENE MEETING", fontSize = 11.sp, fontWeight = FontWeight.Bold)
          }

          Spacer(modifier = Modifier.height(12.dp))

          LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(meetings) { meeting ->
              val isSelected = meeting.id == selectedMeeting?.id
              MeetingLedgerCompactItem(
                meeting = meeting,
                isSelected = isSelected,
                onClick = { viewModel.selectMeeting(meeting) }
              )
            }
          }
        }
      }
      VerticalDivider(color = DarkBorder, modifier = Modifier.fillMaxHeight().width(1.dp))
    }

    // Main Workspace Layout
    Column(
      modifier = Modifier
        .weight(1f)
        .fillMaxHeight()
    ) {
      // Telemetry Header Banner
      TelemetryHeader(
        selectedMeeting = selectedMeeting,
        isSimulating = isSimulating,
        usingMockFallback = usingMockFallback
      )

      // Navigation Tabs
      TabRow(
        selectedTabIndex = selectedTab,
        containerColor = SlateSurface,
        contentColor = AccentCyan,
        indicator = { tabPositions ->
          TabRowDefaults.SecondaryIndicator(
            modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
            color = AccentCyan
          )
        },
        divider = { HorizontalDivider(color = DarkBorder, thickness = 1.dp) }
      ) {
        Tab(
          selected = selectedTab == 0,
          onClick = { selectedTab = 0 },
          text = { Text("BOARDROOM DECK", fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp) },
          icon = { Icon(Icons.Default.Home, contentDescription = "Simulate", modifier = Modifier.size(18.dp)) }
        )
        Tab(
          selected = selectedTab == 1,
          onClick = { selectedTab = 1 },
          text = { Text("SENTIMENT AUDIT", fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp) },
          icon = { Icon(Icons.Default.Face, contentDescription = "Sentiment", modifier = Modifier.size(18.dp)) }
        )
        Tab(
          selected = selectedTab == 2,
          onClick = { selectedTab = 2 },
          text = { Text("QUARTERLY LEDGER", fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp) },
          icon = { Icon(Icons.Default.DateRange, contentDescription = "Ledger", modifier = Modifier.size(18.dp)) }
        )
        Tab(
          selected = selectedTab == 3,
          onClick = { selectedTab = 3 },
          text = { Text("DIRECTIVES & ALERTS", fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp) },
          icon = { Icon(Icons.Default.CheckCircle, contentDescription = "Objectives", modifier = Modifier.size(18.dp)) }
        )
      }

      // Display warning error banner if any
      errorMessage?.let { errorText ->
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .background(AccentAmber.copy(alpha = 0.15f))
            .drawBehind {
              drawLine(
                color = AccentAmber,
                start = Offset(0f, size.height),
                end = Offset(size.width, size.height),
                strokeWidth = 1.dp.toPx()
              )
            }
            .padding(vertical = 8.dp, horizontal = 16.dp)
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Warning, contentDescription = "Warning", tint = AccentAmber, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = errorText,
              color = AccentAmber,
              fontSize = 11.sp,
              fontWeight = FontWeight.Medium
            )
          }
        }
      }

      // Workspace Area Body
      Box(
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth()
          .padding(16.dp)
      ) {
        when (selectedTab) {
          0 -> BoardroomTabScreen(
            selectedMeeting = selectedMeeting,
            isSimulating = isSimulating,
            onSimulateRequest = { viewModel.simulateBoardroomDebate() },
            onConveneNewRequest = { showCreateMeetingDialog = true }
          )
          1 -> SentimentAuditTabScreen(
            selectedMeeting = selectedMeeting
          )
          2 -> LedgerTabScreen(
            meetings = meetings,
            selectedId = selectedMeeting?.id,
            onSelect = { viewModel.selectMeeting(it) },
            onDelete = { viewModel.deleteMeeting(it) },
            onConveneRequest = { showCreateMeetingDialog = true }
          )
          3 -> ResolutionsTabScreen(
            selectedMeeting = selectedMeeting,
            actionItems = selectedActionItems,
            onToggleStatus = { viewModel.toggleActionItemStatus(it) },
            onToggleReminder = { viewModel.toggleActionItemReminder(it) },
            onDeleteAction = { viewModel.deleteActionItem(it) },
            onAddManualAction = { t, o, p, d -> viewModel.addManualActionItem(t, o, p, d) }
          )
        }
      }
    }
  }

  // Convention / Creation Dialogue overlay
  if (showCreateMeetingDialog) {
    CreateMeetingDialog(
      onDismiss = { showCreateMeetingDialog = false },
      onConfirm = { q, t, c, g, s, d ->
        viewModel.createMeeting(q, t, c, g, s, d)
        showCreateMeetingDialog = false
        selectedTab = 0 // Switch to Boardroom tab to see the simulation
      }
    )
  }
}

@Composable
fun TelemetryHeader(
  selectedMeeting: Meeting?,
  isSimulating: Boolean,
  usingMockFallback: Boolean
) {
  val formatter = remember { SimpleDateFormat("HH:mm:ss 'UTC'", Locale.US) }
  var timeString by remember { mutableStateOf(formatter.format(Date())) }

  LaunchedEffect(Unit) {
    while (true) {
      timeString = formatter.format(Date())
      kotlinx.coroutines.delay(1000)
    }
  }

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .background(SlateSurface)
      .drawBehind {
        drawLine(
          color = DarkBorder,
          start = Offset(0f, size.height),
          end = Offset(size.width, size.height),
          strokeWidth = 1.dp.toPx()
        )
      }
      .padding(horizontal = 16.dp, vertical = 12.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween
  ) {
    Column {
      Text(
        text = "XRBLOCKS AGENTIC BOARDROOM",
        fontSize = 11.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = 1.5.sp,
        color = AccentCyan
      )
      Spacer(modifier = Modifier.height(2.dp))
      if (selectedMeeting != null) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(
            text = selectedMeeting.quarter,
            color = TextLightHigh,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(text = "•", color = DarkBorder)
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = selectedMeeting.title,
            color = TextLightMedium,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
      } else {
        Text(text = "No active agenda docket scheduled.", color = TextLightMedium, fontSize = 12.sp)
      }
    }

    // Agent status badge & Live clock
    Column(horizontalAlignment = Alignment.End) {
      Text(
        text = timeString,
        fontSize = 11.sp,
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        color = AccentCyan
      )
      Spacer(modifier = Modifier.height(2.dp))
      Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
          modifier = Modifier
            .size(6.dp)
            .clip(CircleShape)
            .background(if (isSimulating) AccentAmber else if (usingMockFallback) AccentCyan else AccentEmerald)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
          text = if (isSimulating) "AGENT ACTIVE" else if (usingMockFallback) "SIMULATOR CORE" else "DECENTRALIZED LOGS SYNCED",
          fontSize = 9.sp,
          fontWeight = FontWeight.Bold,
          color = TextLightMedium
        )
      }
    }
  }
}

@Composable
fun BoardroomTabScreen(
  selectedMeeting: Meeting?,
  isSimulating: Boolean,
  onSimulateRequest: () -> Unit,
  onConveneNewRequest: () -> Unit
) {
  if (selectedMeeting == null) {
    Column(
      modifier = Modifier.fillMaxSize(),
      verticalArrangement = Arrangement.Center,
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      Icon(Icons.Default.Warning, contentDescription = null, modifier = Modifier.size(48.dp), tint = AccentAmber)
      Spacer(modifier = Modifier.height(12.dp))
      Text("No Boardroom Docket Selected", color = TextLightHigh, fontWeight = FontWeight.Bold, fontSize = 16.sp)
      Spacer(modifier = Modifier.height(4.dp))
      Text("Please convene a meeting to initiate strategy.", color = TextLightMedium, fontSize = 11.sp)
      Spacer(modifier = Modifier.height(16.dp))
      Button(
        onClick = onConveneNewRequest,
        colors = ButtonDefaults.buttonColors(containerColor = AccentCyan, contentColor = DeepSlateBg)
      ) {
         Text("CONVENE FIRST DOCKET", fontWeight = FontWeight.Bold, fontSize = 12.sp)
      }
    }
    return
  }

  Column(modifier = Modifier.fillMaxSize()) {
    // Roundtable Visualization Box
    BoardRoundtableVisualizer(
      isSimulating = isSimulating,
      sentiment = selectedMeeting.sentiment
    )

    Spacer(modifier = Modifier.height(16.dp))

    // Meeting Objectives card
    Card(
      modifier = Modifier.fillMaxWidth(),
      colors = CardDefaults.cardColors(containerColor = SlateSurface),
      shape = RoundedCornerShape(12.dp),
      border = BorderStroke(1.dp, DarkBorder)
    ) {
      Column(modifier = Modifier.padding(14.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Info, contentDescription = null, tint = AccentCyan, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("DOCKET PARAMETERS", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextLightMedium, letterSpacing = 0.5.sp)
          }

          // Active sentiment pill
          Box(
            modifier = Modifier
              .background(
                color = when (selectedMeeting.sentiment) {
                  "Aggressive" -> AccentAmber.copy(alpha = 0.15f)
                  "Defensive" -> SlateSurfaceVariant
                  "Innovative" -> PremiumIndigo.copy(alpha = 0.15f)
                  else -> AccentEmerald.copy(alpha = 0.15f)
                },
                shape = RoundedCornerShape(20.dp)
              )
              .border(
                width = 1.dp,
                color = when (selectedMeeting.sentiment) {
                  "Aggressive" -> AccentAmber
                  "Defensive" -> TextLightMedium
                  "Innovative" -> PremiumIndigo
                  else -> AccentEmerald
                },
                shape = RoundedCornerShape(20.dp)
              )
              .padding(horizontal = 8.dp, vertical = 2.dp)
          ) {
            Text(
              text = selectedMeeting.sentiment.uppercase(),
              fontSize = 9.sp,
              fontWeight = FontWeight.ExtraBold,
              color = when (selectedMeeting.sentiment) {
                "Aggressive" -> AccentAmber
                "Defensive" -> TextLightHigh
                "Innovative" -> AccentCyan
                else -> AccentEmerald
              }
            )
          }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Text(
          text = selectedMeeting.title,
          fontSize = 15.sp,
          fontWeight = FontWeight.Bold,
          color = TextLightHigh
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = "Quarterly Goals: ${selectedMeeting.goals}",
          fontSize = 12.sp,
          color = TextLightMedium,
          lineHeight = 16.sp
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = "Presided by: ${selectedMeeting.chairman} | Compiled Local Registry: ${selectedMeeting.date}",
          fontSize = 10.sp,
          color = AccentCyan.copy(alpha = 0.8f),
          fontWeight = FontWeight.Medium
        )
      }
    }

    Spacer(modifier = Modifier.height(16.dp))

    // Interactive simul panel
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Text(
        text = "BOARDROOM DISCUSSIONS FEED",
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        color = TextLightMedium,
        letterSpacing = 0.8.sp
      )

      Button(
        onClick = onSimulateRequest,
        enabled = !isSimulating,
        colors = ButtonDefaults.buttonColors(containerColor = AccentCyan, contentColor = DeepSlateBg, disabledContainerColor = SlateSurfaceVariant),
        modifier = Modifier
          .height(38.dp)
          .testTag("simulate_debate_button")
      ) {
        if (isSimulating) {
          CircularProgressIndicator(modifier = Modifier.size(16.dp), color = DeepSlateBg, strokeWidth = 2.dp)
          Spacer(modifier = Modifier.width(6.dp))
          Text("GENERATING TRANSCRIPT...", fontSize = 11.sp, fontWeight = FontWeight.Bold)
        } else {
          Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text(if (selectedMeeting.transcript.isEmpty()) "BEGIN AI DEBATE" else "RE-SIMULATE STRATEGY", fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
      }
    }

    Spacer(modifier = Modifier.height(10.dp))

    // Conversation thread container
    Box(
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth()
        .border(1.dp, DarkBorder, RoundedCornerShape(12.dp))
        .background(SlateSurface.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
        .padding(12.dp)
    ) {
      if (isSimulating) {
        Column(
          modifier = Modifier.fillMaxSize(),
          verticalArrangement = Arrangement.Center,
          horizontalAlignment = Alignment.CenterHorizontally
        ) {
          LinearProgressIndicator(color = AccentCyan, trackColor = DarkBorder)
          Spacer(modifier = Modifier.height(16.dp))
          Text("AGENT CONFLICT PROTOCOL IN REAL-TIME ACTION...", color = TextLightHigh, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
          Text("Clara, CFO-Bot, Founder AI, and ESG-X are debating strategy metrics.", color = TextLightMedium, fontSize = 11.sp)
        }
      } else if (selectedMeeting.transcript.isEmpty()) {
        Column(
          modifier = Modifier.fillMaxSize(),
          verticalArrangement = Arrangement.Center,
          horizontalAlignment = Alignment.CenterHorizontally
        ) {
          Icon(Icons.Default.MailOutline, contentDescription = null, tint = TextLightMedium, modifier = Modifier.size(36.dp))
          Spacer(modifier = Modifier.height(8.dp))
          Text("No Transcript Records Compiled.", color = TextLightHigh, fontWeight = FontWeight.Bold, fontSize = 14.sp)
          Spacer(modifier = Modifier.height(4.dp))
          Text("Initiate 'BEGIN AI DEBATE' to simulate boardroom synthesis.", color = TextLightMedium, fontSize = 11.sp, textAlign = TextAlign.Center)
        }
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          val dialogs = parseDialogueLines(selectedMeeting.transcript)
          items(dialogs) { dlg ->
            DialogueBubble(dlg = dlg)
          }
        }
      }
    }
  }
}

@Composable
fun BoardRoundtableVisualizer(isSimulating: Boolean, sentiment: String) {
  Box(
    modifier = Modifier
      .fillMaxWidth()
      .height(140.dp)
      .background(SlateSurface.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
      .border(1.dp, DarkBorder, RoundedCornerShape(12.dp)),
    contentAlignment = Alignment.Center
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val center = Offset(size.width / 2f, size.height / 2f)
      val radius = 40.dp.toPx()

      // Drawing structural deck grid
      drawCircle(
        color = AccentCyan.copy(alpha = 0.1f),
        radius = radius + 22.dp.toPx(),
        style = Stroke(width = 1.5.dp.toPx())
      )

      drawCircle(
        color = AccentCyan.copy(alpha = 0.25f),
        radius = radius,
        style = Stroke(
          width = 1.dp.toPx(),
          pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
        )
      )
    }

    BoardAgentAvatar(
      name = "Clara (CEO)",
      role = "Expansion",
      isActive = isSimulating,
      color = AccentCyan,
      modifier = Modifier
        .align(Alignment.TopCenter)
        .padding(top = 4.dp)
    )

    BoardAgentAvatar(
      name = "CFO-Bot",
      role = "Capital",
      isActive = isSimulating,
      color = AccentAmber,
      modifier = Modifier
        .align(Alignment.CenterEnd)
        .padding(end = 12.dp)
    )

    BoardAgentAvatar(
      name = "Founder AI",
      role = "Core R&D",
      isActive = isSimulating,
      color = PremiumIndigo,
      modifier = Modifier
        .align(Alignment.CenterStart)
        .padding(start = 12.dp)
    )

    BoardAgentAvatar(
      name = "ESG-X",
      role = "Compliance",
      isActive = isSimulating,
      color = AccentEmerald,
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .padding(bottom = 4.dp)
    )

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      Text(
        text = "XRBLOCKS",
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        color = AccentCyan,
        letterSpacing = 1.5.sp
      )
      Text(
        text = sentiment.uppercase(),
        fontSize = 8.sp,
        fontWeight = FontWeight.ExtraBold,
        color = TextLightMedium
      )
    }
  }
}

@Composable
fun BoardAgentAvatar(
  name: String,
  role: String,
  isActive: Boolean,
  color: Color,
  modifier: Modifier = Modifier
) {
  Column(
    modifier = modifier.width(72.dp),
    horizontalAlignment = Alignment.CenterHorizontally
  ) {
    Box(
      modifier = Modifier
        .size(28.dp)
        .clip(CircleShape)
        .background(SlateSurface)
        .border(
          width = if (isActive) 2.dp else 1.dp,
          color = if (isActive) color else color.copy(alpha = 0.4f),
          shape = CircleShape
        ),
      contentAlignment = Alignment.Center
    ) {
      Text(
        text = name.first().toString(),
        fontWeight = FontWeight.Bold,
        color = color,
        fontSize = 11.sp
      )
      if (isActive) {
        val infiniteTransition = rememberInfiniteTransition(label = "pulse")
        val glowAlpha by infiniteTransition.animateFloat(
          initialValue = 0.1f,
          targetValue = 0.4f,
          animationSpec = infiniteRepeatable(
            animation = tween(800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
          ),
          label = "glow"
        )
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(color.copy(alpha = glowAlpha))
        )
      }
    }
    Text(
      text = name.split(" ").first(),
      fontSize = 8.sp,
      fontWeight = FontWeight.Bold,
      color = TextLightHigh,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis
    )
    Text(
      text = role,
      fontSize = 6.sp,
      color = TextLightMedium,
      maxLines = 1
    )
  }
}

// Compact selector for meeting cards
@Composable
fun MeetingLedgerCompactItem(
  meeting: Meeting,
  isSelected: Boolean,
  onClick: () -> Unit
) {
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .clickable { onClick() },
    colors = CardDefaults.cardColors(
      containerColor = if (isSelected) SlateSurfaceVariant.copy(alpha = 0.7f) else SlateSurface.copy(alpha = 0.4f)
    ),
    border = BorderStroke(1.dp, if (isSelected) AccentCyan else DarkBorder),
    shape = RoundedCornerShape(8.dp)
  ) {
    Column(modifier = Modifier.padding(10.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = meeting.quarter,
          fontSize = 11.sp,
          fontWeight = FontWeight.ExtraBold,
          color = if (isSelected) AccentCyan else TextLightHigh
        )
        Box(
          modifier = Modifier
            .size(6.dp)
            .clip(CircleShape)
            .background(if (meeting.transcript.isEmpty()) AccentAmber else AccentEmerald)
        )
      }
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = meeting.title,
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium,
        color = TextLightMedium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    }
  }
}

@Composable
fun LedgerTabScreen(
  meetings: List<Meeting>,
  selectedId: Int?,
  onSelect: (Meeting) -> Unit,
  onDelete: (Meeting) -> Unit,
  onConveneRequest: () -> Unit
) {
  Column(modifier = Modifier.fillMaxSize()) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Text(
        text = "HISTORIC QUARTERLY DOCK_METADATA",
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        color = TextLightMedium,
        letterSpacing = 1.sp
      )
      Button(
        onClick = onConveneRequest,
        colors = ButtonDefaults.buttonColors(containerColor = PremiumIndigo),
        modifier = Modifier
          .height(36.dp)
          .testTag("ledger_convene_button")
      ) {
        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text("CONVENE NEW DOCKET", fontSize = 11.sp, fontWeight = FontWeight.Bold)
      }
    }

    Spacer(modifier = Modifier.height(14.dp))

    if (meetings.isEmpty()) {
      Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text("No scheduled boardroom agendas compiled to ledger.", color = TextLightMedium)
      }
    } else {
      LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        items(meetings) { meeting ->
          Card(
            modifier = Modifier
              .fillMaxWidth()
              .border(
                1.dp,
                if (selectedId == meeting.id) AccentCyan else DarkBorder,
                RoundedCornerShape(12.dp)
              )
              .clickable { onSelect(meeting) },
            colors = CardDefaults.cardColors(containerColor = SlateSurface)
          ) {
            Column(modifier = Modifier.padding(14.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Text(
                    text = meeting.quarter,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp,
                    color = AccentCyan
                  )
                  Spacer(modifier = Modifier.width(10.dp))
                  Box(
                    modifier = Modifier
                      .background(SlateSurfaceVariant, RoundedCornerShape(20.dp))
                      .padding(horizontal = 8.dp, vertical = 2.dp)
                  ) {
                    Text(
                      text = meeting.sentiment.uppercase(),
                      fontSize = 8.sp,
                      fontWeight = FontWeight.Bold,
                      color = TextLightHigh
                    )
                  }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                  Box(
                    modifier = Modifier
                      .background(
                        if (meeting.transcript.isEmpty()) AccentAmber.copy(alpha = 0.15f) else AccentEmerald.copy(alpha = 0.15f),
                        RoundedCornerShape(4.dp)
                      )
                      .padding(horizontal = 6.dp, vertical = 2.dp)
                  ) {
                    Text(
                      text = if (meeting.transcript.isEmpty()) "PENDING SIMUL" else "SUMMARIZED",
                      fontSize = 8.sp,
                      color = if (meeting.transcript.isEmpty()) AccentAmber else AccentEmerald,
                      fontWeight = FontWeight.Bold
                    )
                  }
                  Spacer(modifier = Modifier.width(8.dp))
                  IconButton(
                    onClick = { onDelete(meeting) },
                    modifier = Modifier.size(24.dp)
                  ) {
                    Icon(
                      imageVector = Icons.Default.Delete,
                      contentDescription = "Delete",
                      tint = MaterialTheme.colorScheme.error,
                      modifier = Modifier.size(16.dp)
                    )
                  }
                }
              }

              Spacer(modifier = Modifier.height(8.dp))
              Text(
                text = meeting.title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = TextLightHigh
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = "Core Objectives: ${meeting.goals}",
                fontSize = 12.sp,
                color = TextLightMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
              )
              Spacer(modifier = Modifier.height(8.dp))
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text(
                  text = "Host: ${meeting.chairman} | Agenda Registry: ${meeting.date}",
                  fontSize = 10.sp,
                  color = TextLightMedium
                )
                if (selectedId == meeting.id) {
                  Text(
                    text = "ACTIVE WORKSPACE",
                    fontSize = 10.sp,
                    color = AccentCyan,
                    fontWeight = FontWeight.Bold
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun ResolutionsTabScreen(
  selectedMeeting: Meeting?,
  actionItems: List<ActionItem>,
  onToggleStatus: (ActionItem) -> Unit,
  onToggleReminder: (ActionItem) -> Unit,
  onDeleteAction: (Int) -> Unit,
  onAddManualAction: (String, String, String, String) -> Unit
) {
  if (selectedMeeting == null) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
      Text("No boardroom meeting selected for review.", color = TextLightMedium)
    }
    return
  }

  var textActionInput by remember { mutableStateOf("") }
  var selectedOwner by remember { mutableStateOf("Clara (CEO)") }
  var selectedPriority by remember { mutableStateOf("Medium") }

  val defaultDueDate = remember {
    val cal = java.util.Calendar.getInstance()
    cal.add(java.util.Calendar.DAY_OF_YEAR, 7)
    java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(cal.time)
  }
  var textDueDateInput by remember { mutableStateOf(defaultDueDate) }

  val owners = listOf("Clara (CEO)", "CFO-Bot", "Founder AI", "ESG-X")
  val priorities = listOf("High", "Medium", "Low")

  val activeAlerts = remember(actionItems) {
    val list = mutableListOf<Pair<ActionItem, String>>()
    val nowMs = System.currentTimeMillis()
    val sdf = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
    for (item in actionItems) {
      if (item.status != "Completed" && item.reminderActive && item.dueDate.isNotEmpty()) {
        try {
          val date = sdf.parse(item.dueDate)
          if (date != null) {
            val diffMs = date.time - nowMs
            val diffDays = (diffMs / (1000 * 60 * 60 * 24)).toInt() + 1
            
            val agentAdvice = when {
              item.owner.contains("Clara", true) -> "Clara (CEO) - Strategic Expansion: Prepare telemetry charts for spatial ledger launch."
              item.owner.contains("CFO", true) -> "CFO-Bot - Cash Cap Safeguards: Capital margin check is due in $diffDays days. Hold caps!"
              item.owner.contains("Founder", true) -> "Founder AI - Protocol Hardening: Space consensus update scheduled in $diffDays days."
              else -> "ESG-X - Compliance shielding: Orbital regulatory treaties must be filed with admin officers."
            }

            if (diffDays <= 7) {
              val urgency = if (diffDays <= 2) "IMMEDIATE ATTENTION" else "PENDING AGENT ALARM"
              list.add(item to "[$urgency] Target in $diffDays days: $agentAdvice")
            }
          }
        } catch (e: Exception) {
          list.add(item to "[STANDBY CHECKPOINT] Target in ${item.dueDate}: ${item.task} for ${item.owner}")
        }
      }
    }
    list
  }

  Column(modifier = Modifier.fillMaxSize()) {
    LazyColumn(
      modifier = Modifier.weight(1f),
      verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
      // Preamble Consensus Card
      item {
        Card(
          modifier = Modifier.fillMaxWidth(),
          colors = CardDefaults.cardColors(containerColor = SlateSurface),
          border = BorderStroke(1.dp, DarkBorder),
          shape = RoundedCornerShape(12.dp)
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Default.Star, contentDescription = null, tint = AccentCyan, modifier = Modifier.size(20.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "OFFICIAL MINUTES SUMMARY FOR ${selectedMeeting.quarter}",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = AccentCyan,
                letterSpacing = 0.5.sp
              )
            }
            Spacer(modifier = Modifier.height(10.dp))
            if (selectedMeeting.summary.isEmpty()) {
              Text(
                text = "Consensus summary records not formulated yet. Run 'BEGIN AI DEBATE' on the Boardroom Deck to generate strategic consensus minutes automatically.",
                fontSize = 12.sp,
                color = TextLightMedium,
                lineHeight = 18.sp
              )
            } else {
              Text(
                text = selectedMeeting.summary,
                fontSize = 13.sp,
                color = TextLightHigh,
                lineHeight = 20.sp,
                fontFamily = FontFamily.Serif
              )
            }
          }
        }
      }

      // Automated Agent Standby Reminders Card
      item {
        Card(
          modifier = Modifier.fillMaxWidth(),
          colors = CardDefaults.cardColors(containerColor = SlateSurface),
          border = BorderStroke(1.dp, if (activeAlerts.isNotEmpty()) AccentAmber else DarkBorder),
          shape = RoundedCornerShape(12.dp)
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Default.Notifications,
                contentDescription = "Alerts",
                tint = if (activeAlerts.isNotEmpty()) AccentAmber else AccentEmerald,
                modifier = Modifier.size(18.dp)
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "AUTOMATED PROTOCOL ALERT REMINDERS",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = if (activeAlerts.isNotEmpty()) AccentAmber else AccentEmerald,
                letterSpacing = 0.5.sp
              )
            }
            Spacer(modifier = Modifier.height(10.dp))
            if (activeAlerts.isEmpty()) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.CheckCircle, contentDescription = "Active", tint = AccentEmerald, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = "All tactical directives are optimized. Active agent notification checks are in standby mode.",
                  fontSize = 12.sp,
                  color = TextLightMedium,
                  lineHeight = 18.sp
                )
              }
            } else {
              Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                activeAlerts.forEach { (_, text) ->
                  Box(
                    modifier = Modifier
                      .fillMaxWidth()
                      .background(DeepSlateBg, RoundedCornerShape(4.dp))
                      .padding(8.dp)
                  ) {
                    Text(
                      text = text,
                      fontSize = 12.sp,
                      color = TextLightHigh,
                      lineHeight = 18.sp
                    )
                  }
                }
              }
            }
          }
        }
      }

      // Objectives Header
      item {
        Text(
          text = "TACTICAL DIRECTIVES & ACTIONABLE REQUISITIONS (${actionItems.size})",
          fontSize = 11.sp,
          fontWeight = FontWeight.Bold,
          color = TextLightMedium,
          letterSpacing = 1.sp
        )
      }

      // Action Items List
      if (actionItems.isEmpty()) {
        item {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(100.dp)
              .border(1.dp, DarkBorder, RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center
          ) {
            Text("No tactical action items formulated in ledger.", color = TextLightMedium, fontSize = 11.sp)
          }
        }
      } else {
        items(actionItems) { item ->
          ActionItemRow(
            item = item,
            onToggle = { onToggleStatus(item) },
            onToggleReminder = { onToggleReminder(item) },
            onDelete = { onDeleteAction(item.id) }
          )
        }
      }

      // Requisitions Append Form
      item {
        Card(
          modifier = Modifier.fillMaxWidth(),
          colors = CardDefaults.cardColors(containerColor = SlateSurface.copy(alpha = 0.5f)),
          border = BorderStroke(1.dp, DarkBorder),
          shape = RoundedCornerShape(12.dp)
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
            Text(
              text = "APPEND MANUAL DIRECTIVE",
              fontSize = 11.sp,
              fontWeight = FontWeight.Bold,
              color = TextLightMedium,
              letterSpacing = 0.5.sp
            )
            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
              value = textActionInput,
              onValueChange = { textActionInput = it },
              label = { Text("Task description", fontSize = 12.sp) },
              modifier = Modifier
                .fillMaxWidth()
                .testTag("new_task_input"),
              colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = AccentCyan,
                unfocusedBorderColor = DarkBorder,
                focusedLabelColor = AccentCyan
              ),
              textStyle = TextStyle(fontSize = 13.sp, color = TextLightHigh)
            )

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
              value = textDueDateInput,
              onValueChange = { textDueDateInput = it },
              label = { Text("Due Date (YYYY-MM-DD)", fontSize = 12.sp) },
              modifier = Modifier
                .fillMaxWidth()
                .testTag("new_duedate_input"),
              colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = AccentCyan,
                unfocusedBorderColor = DarkBorder,
                focusedLabelColor = AccentCyan
              ),
              textStyle = TextStyle(fontSize = 13.sp, color = TextLightHigh)
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Selector of owner
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Column {
                Text("OWNER", color = TextLightMedium, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                  owners.forEach { o ->
                    val isOwnerSel = selectedOwner == o
                    Box(
                      modifier = Modifier
                        .background(
                          if (isOwnerSel) AccentCyan.copy(alpha = 0.15f) else Color.Transparent,
                          RoundedCornerShape(4.dp)
                        )
                        .border(1.dp, if (isOwnerSel) AccentCyan else DarkBorder, RoundedCornerShape(4.dp))
                        .clickable { selectedOwner = o }
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                    ) {
                      Text(o.split(" ").first(), color = if (isOwnerSel) AccentCyan else TextLightHigh, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                  }
                }
              }

              Column(horizontalAlignment = Alignment.End) {
                Text("PRIORITY", color = TextLightMedium, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                  priorities.forEach { p ->
                    val isPriSel = selectedPriority == p
                    Box(
                      modifier = Modifier
                        .background(
                          if (isPriSel) AccentAmber.copy(alpha = 0.15f) else Color.Transparent,
                          RoundedCornerShape(4.dp)
                        )
                        .border(1.dp, if (isPriSel) AccentAmber else DarkBorder, RoundedCornerShape(4.dp))
                        .clickable { selectedPriority = p }
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                    ) {
                      Text(p, color = if (isPriSel) AccentAmber else TextLightHigh, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                  }
                }
              }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Button(
              onClick = {
                if (textActionInput.isNotBlank()) {
                  onAddManualAction(textActionInput, selectedOwner, selectedPriority, textDueDateInput)
                  textActionInput = ""
                }
              },
              enabled = textActionInput.isNotBlank(),
              modifier = Modifier
                .align(Alignment.End)
                .testTag("add_directive_button"),
              colors = ButtonDefaults.buttonColors(containerColor = AccentCyan, contentColor = DeepSlateBg)
            ) {
              Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text("ADD DIRECTIVE", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
          }
        }
      }
    }
  }
}

@Composable
fun ActionItemRow(
  item: ActionItem,
  onToggle: () -> Unit,
  onToggleReminder: () -> Unit,
  onDelete: () -> Unit
) {
  val isCompleted = item.status == "Completed"

  Card(
    modifier = Modifier.fillMaxWidth(),
    colors = CardDefaults.cardColors(containerColor = SlateSurface.copy(alpha = 0.6f)),
    border = BorderStroke(1.dp, DarkBorder)
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Checkbox(
        checked = isCompleted,
        onCheckedChange = { onToggle() },
        colors = CheckboxDefaults.colors(
          checkedColor = AccentCyan,
          uncheckedColor = TextLightMedium,
          checkmarkColor = DeepSlateBg
        )
      )

      Spacer(modifier = Modifier.width(6.dp))

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = item.task,
          fontSize = 13.sp,
          fontWeight = FontWeight.Medium,
          color = if (isCompleted) TextLightMedium else TextLightHigh,
          style = TextStyle(
            textDecoration = if (isCompleted) androidx.compose.ui.text.style.TextDecoration.LineThrough else null
          )
        )
        Spacer(modifier = Modifier.height(4.dp))
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          // Owner Tag
          Box(
            modifier = Modifier
              .background(SlateSurfaceVariant, RoundedCornerShape(4.dp))
              .padding(horizontal = 6.dp, vertical = 2.dp)
          ) {
            Text(item.owner, fontSize = 8.sp, color = TextLightHigh, fontWeight = FontWeight.Bold)
          }

          // Priority Tag
          val pColor = when (item.priority) {
            "High" -> Color(0xFFFF5252)
            "Medium" -> AccentAmber
            else -> AccentCyan
          }
          Box(
            modifier = Modifier
              .background(pColor.copy(alpha = 0.15f), RoundedCornerShape(4.dp))
              .border(0.5.dp, pColor, RoundedCornerShape(4.dp))
              .padding(horizontal = 6.dp, vertical = 2.dp)
          ) {
            Text(item.priority.uppercase(), fontSize = 8.sp, color = pColor, fontWeight = FontWeight.Bold)
          }

          // Due Date Tag
          if (item.dueDate.isNotEmpty()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                Icons.Default.DateRange,
                contentDescription = null,
                tint = AccentAmber,
                modifier = Modifier.size(11.dp)
              )
              Spacer(modifier = Modifier.width(3.dp))
              Text(
                text = "Target: ${item.dueDate}",
                fontSize = 8.sp,
                color = AccentAmber,
                fontWeight = FontWeight.SemiBold
              )
            }
          }
        }
      }

      // Bell Alert Toggle icon button
      val bellTint = if (item.reminderActive) AccentCyan else TextLightMedium.copy(alpha = 0.35f)
      IconButton(
        onClick = onToggleReminder,
        modifier = Modifier.size(32.dp).testTag("action_reminder_${item.id}")
      ) {
        Icon(
          imageVector = Icons.Default.Notifications,
          contentDescription = "Toggle Reminders",
          tint = bellTint,
          modifier = Modifier.size(16.dp)
        )
      }

      IconButton(
        onClick = onDelete,
        modifier = Modifier.size(32.dp)
      ) {
        Icon(
          Icons.Default.Delete,
          contentDescription = "Delete",
          tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f),
          modifier = Modifier.size(16.dp)
        )
      }
    }
  }
}

@Composable
fun SentimentAuditTabScreen(
  selectedMeeting: Meeting?
) {
  if (selectedMeeting == null) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
      Text("No boardroom meeting selected for sentiment audit.", color = TextLightMedium)
    }
    return
  }

  val rawTranscript = selectedMeeting.transcript
  val decodedDialogue = parseDialogueLines(rawTranscript)
  val sentimentMode = selectedMeeting.sentiment
  
  val sentimentColor = when (sentimentMode) {
    "Innovative" -> AccentCyan
    "Aggressive" -> PremiumIndigo
    "Defensive" -> AccentAmber
    else -> AccentEmerald
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState()),
    verticalArrangement = Arrangement.spacedBy(16.dp)
  ) {
    // Overall Alignment & Audit Card
    Card(
      modifier = Modifier.fillMaxWidth(),
      colors = CardDefaults.cardColors(containerColor = SlateSurface),
      border = BorderStroke(1.dp, sentimentColor.copy(alpha = 0.5f)),
      shape = RoundedCornerShape(12.dp)
    ) {
      Column(modifier = Modifier.padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Default.Info, contentDescription = "Sentiment Info", tint = sentimentColor, modifier = Modifier.size(24.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "AI OFFICER SENTIMENT METRICS: ${sentimentMode.uppercase()}",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = sentimentColor,
            letterSpacing = 0.5.sp
          )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
          text = "Quarterly discussion parsed successfully. The board convened with a $sentimentMode approach, analyzing strategic trade-offs across capital expenditures, compliant expansion systems, and software engineering performance.",
          fontSize = 13.sp,
          color = TextLightHigh,
          lineHeight = 20.sp
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        Text(
          text = "POLARIZATION LEVEL & DISCUSSION DENSITY",
          fontSize = 10.sp,
          fontWeight = FontWeight.Bold,
          color = TextLightMedium,
          letterSpacing = 0.5.sp
        )
        Spacer(modifier = Modifier.height(6.dp))
        LinearProgressIndicator(
          progress = {
            when (sentimentMode) {
              "Aggressive" -> 0.85f
              "Defensive" -> 0.45f
              "Innovative" -> 0.70f
              else -> 0.30f
            }
          },
          modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
          color = sentimentColor,
          trackColor = DarkBorder
        )
        Spacer(modifier = Modifier.height(4.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Text("Stagnation / Safety", fontSize = 10.sp, color = TextLightMedium)
          Text("Alignment / Synergy", fontSize = 10.sp, color = TextLightMedium)
        }
      }
    }

    // Positive vs Negative Focus Areas Title
    Text(
      text = "SENTIMENT TOPOLOGICAL MAPPING",
      fontSize = 11.sp,
      fontWeight = FontWeight.Bold,
      color = TextLightMedium,
      letterSpacing = 1.sp
    )

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
      // Positive Areas Card
      Card(
        modifier = Modifier.weight(1.5f),
        colors = CardDefaults.cardColors(containerColor = SlateSurface.copy(alpha = 0.6f)),
        border = BorderStroke(1.dp, AccentEmerald.copy(alpha = 0.3f))
      ) {
        Column(modifier = Modifier.padding(12.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Check, contentDescription = "Positive", tint = AccentEmerald, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("POSITIVE ALIGNMENT", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = AccentEmerald)
          }
          Spacer(modifier = Modifier.height(8.dp))
          
          val positiveTopics = when (sentimentMode) {
            "Aggressive" -> listOf(
              "Scaling scalability index targets",
              "Unlocking immediate venture pilot speeds",
              "Bold decentralized market leadership"
            )
            "Defensive" -> listOf(
              "Security and compliance safety checks",
              "Harkening engineering resources to remove tech-debt",
              "Extended runway metrics (+22 months)"
            )
            "Innovative" -> listOf(
              "Spatial consensus patent filings",
              "Low latency cryptographic state bindings",
              "Unlocking direct web3 developer grants"
            )
            else -> listOf(
              "Sustainable long-term performance stability",
              "Clear compliance register updates",
              "Predictable 18% cost optimizations"
            )
          }
          
          positiveTopics.forEach { topic ->
            Text(
              text = "• $topic",
              fontSize = 12.sp,
              color = TextLightHigh,
              lineHeight = 16.sp,
              modifier = Modifier.padding(vertical = 4.dp)
            )
          }
        }
      }

      // Concerns & Friction Card
      Card(
        modifier = Modifier.weight(1.5f),
        colors = CardDefaults.cardColors(containerColor = SlateSurface.copy(alpha = 0.6f)),
        border = BorderStroke(1.dp, AccentAmber.copy(alpha = 0.3f))
      ) {
        Column(modifier = Modifier.padding(12.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Warning, contentDescription = "Friction", tint = AccentAmber, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("CONCERNS & FRICTION", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = AccentAmber)
          }
          Spacer(modifier = Modifier.height(8.dp))
          
          val negativeTopics = when (sentimentMode) {
            "Aggressive" -> listOf(
              "CFO-Bot: Capital burn reduces liquid runway to sub-eight months.",
              "ESG-X: Jurisdictional regulatory compliance gaps with radio treaties.",
              "Router credit routing reserve overheads"
            )
            "Defensive" -> listOf(
              "Clara: Hiring stagnation risks standard delivery targets.",
              "Pause in active blockchain commercial expansion",
              "Severe macro-tightening constraints"
            )
            "Innovative" -> listOf(
              "High primary capital structure requirements",
              "Complicated mathematical security validation",
              "Class-action open-source copyright audits"
            )
            else -> listOf(
              "Stagnation due to incremental velocity controls",
              "Missed breakthrough market momentum windows",
              "Rigid pre-audit check bottleneck logs"
            )
          }
          
          negativeTopics.forEach { topic ->
            Text(
              text = "• $topic",
              fontSize = 12.sp,
              color = TextLightHigh,
              lineHeight = 16.sp,
              modifier = Modifier.padding(vertical = 4.dp)
            )
          }
        }
      }
    }

    // Recurring Themes
    Card(
      modifier = Modifier.fillMaxWidth(),
      colors = CardDefaults.cardColors(containerColor = SlateSurface),
      border = BorderStroke(1.dp, DarkBorder)
    ) {
      Column(modifier = Modifier.padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Default.Menu, contentDescription = "Themes", tint = AccentCyan, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("RECURRING CORE THEMES & BOARD CONCERNS", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = AccentCyan)
        }
        Spacer(modifier = Modifier.height(12.dp))
        
        Text(
          text = "• Risk Management vs Scaling Velocity: Ongoing operational struggle where Clara (CEO) drives rapid prototyping, and CFO-Bot clamps budgets to build liquidity runway.",
          fontSize = 12.sp,
          color = TextLightHigh,
          lineHeight = 18.sp,
          modifier = Modifier.padding(bottom = 6.dp)
        )
        Text(
          text = "• Regulatory Shielding Protocol: An active recognition of international compliance treaties led by ESG-X to shield developer telemetry nodes before public launch.",
          fontSize = 12.sp,
          color = TextLightHigh,
          lineHeight = 18.sp,
          modifier = Modifier.padding(bottom = 6.dp)
        )
        Text(
          text = "• Cryptographic Architecture Integrity: Consistent backing from Founder AI to secure military-grade firmware deployment on physical hardware elements.",
          fontSize = 12.sp,
          color = TextLightHigh,
          lineHeight = 18.sp
        )
      }
    }

    // Recommendation Banner
    Card(
      modifier = Modifier.fillMaxWidth(),
      colors = CardDefaults.cardColors(containerColor = PremiumIndigo.copy(alpha = 0.1f)),
      border = BorderStroke(1.dp, PremiumIndigo.copy(alpha = 0.5f))
    ) {
      Row(
        modifier = Modifier.padding(16.dp),
        verticalAlignment = Alignment.Top
      ) {
        Icon(Icons.Default.Star, contentDescription = "Insight", tint = AccentCyan, modifier = Modifier.size(24.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Column {
          Text(text = "EXECUTIVE DEBATE RECOMMENDATIONS", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AccentCyan)
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = "To optimize future boardroom strategies: Pre-emptively allocate safe operational capital pools (e.g. 400K limits) to satisfy CFO-Bot before pushing expansion. Meanwhile, coordinate regulatory files 10 days ahead with ESG-X to clear the path for Founder AI's code updates.",
            fontSize = 13.sp,
            color = TextLightHigh,
            lineHeight = 18.sp
          )
        }
      }
    }
  }
}

// Conversation dialogue bubble styling
@Composable
fun DialogueBubble(dlg: BoardroomDialogueLine) {
  val avatarColor = when {
    dlg.sender.contains("Clara", true) -> AccentCyan
    dlg.sender.contains("CFO", true) -> AccentAmber
    dlg.sender.contains("Founder", true) -> PremiumIndigo
    else -> AccentEmerald
  }

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(vertical = 4.dp),
    horizontalArrangement = Arrangement.spacedBy(10.dp)
  ) {
    // Left Avatar Symbol
    Box(
      modifier = Modifier
        .size(32.dp)
        .clip(CircleShape)
        .background(SlateSurfaceVariant)
        .border(1.dp, avatarColor, CircleShape),
      contentAlignment = Alignment.Center
    ) {
      Text(
        text = dlg.sender.first().toString(),
        color = avatarColor,
        fontWeight = FontWeight.Bold,
        fontSize = 12.sp
      )
    }

    // Message Envelope
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = dlg.sender,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        color = avatarColor
      )
      Spacer(modifier = Modifier.height(2.dp))
      Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = SlateSurfaceVariant.copy(alpha = 0.4f)),
        border = BorderStroke(0.5.dp, DarkBorder)
      ) {
        Text(
          text = dlg.text,
          fontSize = 12.sp,
          color = TextLightHigh,
          modifier = Modifier.padding(10.dp),
          lineHeight = 16.sp
        )
      }
    }
  }
}

// Custom Docket Convention Overlay Dialogue
@Composable
fun CreateMeetingDialog(
  onDismiss: () -> Unit,
  onConfirm: (quarter: String, title: String, chairman: String, goals: String, sentiment: String, date: String) -> Unit
) {
  var quarterInput by remember { mutableStateOf("Q3 2026") }
  var titleInput by remember { mutableStateOf("") }
  var chairmanInput by remember { mutableStateOf("Clara (CEO)") }
  var goalsInput by remember { mutableStateOf("") }
  var sentimentInput by remember { mutableStateOf("Innovative") }

  val chairmans = listOf("Clara (CEO)", "CFO-Bot", "Founder AI", "ESG-X")
  val sentiments = listOf("Innovative", "Aggressive", "Defensive", "Balanced")

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(
        "CONVENE QUARTERLY DOCKET",
        color = AccentCyan,
        fontSize = 14.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.sp
      )
    },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        OutlinedTextField(
          value = quarterInput,
          onValueChange = { quarterInput = it },
          label = { Text("Target fiscal Quarter", fontSize = 12.sp) },
          colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = AccentCyan, unfocusedBorderColor = DarkBorder, focusedLabelColor = AccentCyan),
          modifier = Modifier.fillMaxWidth(),
          textStyle = TextStyle(fontSize = 13.sp, color = TextLightHigh)
        )

        OutlinedTextField(
          value = titleInput,
          onValueChange = { titleInput = it },
          label = { Text("Meeting Directive Title", fontSize = 12.sp) },
          colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = AccentCyan, unfocusedBorderColor = DarkBorder, focusedLabelColor = AccentCyan),
          modifier = Modifier.fillMaxWidth().testTag("add_meeting_title_input"),
          textStyle = TextStyle(fontSize = 13.sp, color = TextLightHigh)
        )

        OutlinedTextField(
          value = goalsInput,
          onValueChange = { goalsInput = it },
          label = { Text("Core Goals and Directives", fontSize = 12.sp) },
          colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = AccentCyan, unfocusedBorderColor = DarkBorder, focusedLabelColor = AccentCyan),
          modifier = Modifier.fillMaxWidth().testTag("add_meeting_goals_input"),
          textStyle = TextStyle(fontSize = 13.sp, color = TextLightHigh)
        )

        Column {
          Text("CHAIRMAN PRESIDING", color = TextLightMedium, fontSize = 9.sp, fontWeight = FontWeight.Bold)
          Spacer(modifier = Modifier.height(4.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            chairmans.forEach { c ->
              val isSel = chairmanInput == c
              Box(
                modifier = Modifier
                  .background(if (isSel) AccentCyan.copy(alpha = 0.15f) else Color.Transparent, RoundedCornerShape(4.dp))
                  .border(1.dp, if (isSel) AccentCyan else DarkBorder, RoundedCornerShape(4.dp))
                  .clickable { chairmanInput = c }
                  .padding(horizontal = 6.dp, vertical = 4.dp)
              ) {
                Text(c.split(" ").first(), color = if (isSel) AccentCyan else TextLightHigh, fontSize = 9.sp, fontWeight = FontWeight.Bold)
              }
            }
          }
        }

        Column {
          Text("SENTIMENT TRACK", color = TextLightMedium, fontSize = 9.sp, fontWeight = FontWeight.Bold)
          Spacer(modifier = Modifier.height(4.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            sentiments.forEach { s ->
              val isSel = sentimentInput == s
              Box(
                modifier = Modifier
                  .background(if (isSel) AccentAmber.copy(alpha = 0.15f) else Color.Transparent, RoundedCornerShape(4.dp))
                  .border(1.dp, if (isSel) AccentAmber else DarkBorder, RoundedCornerShape(4.dp))
                  .clickable { sentimentInput = s }
                  .padding(horizontal = 6.dp, vertical = 4.dp)
              ) {
                Text(s, color = if (isSel) AccentAmber else TextLightHigh, fontSize = 9.sp, fontWeight = FontWeight.Bold)
              }
            }
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (titleInput.isNotBlank() && goalsInput.isNotBlank()) {
            val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            onConfirm(quarterInput, titleInput, chairmanInput, goalsInput, sentimentInput, dateStr)
          }
        },
        enabled = titleInput.isNotBlank() && goalsInput.isNotBlank(),
        colors = ButtonDefaults.buttonColors(containerColor = AccentCyan, contentColor = DeepSlateBg),
        modifier = Modifier.testTag("dialog_confirm_button")
      ) {
        Text("CONVENE", fontWeight = FontWeight.Bold, fontSize = 11.sp)
      }
    },
    dismissButton = {
      TextButton(onClick = { onDismiss() }) {
        Text("ABORT", color = TextLightMedium, fontSize = 11.sp, fontWeight = FontWeight.Bold)
      }
    },
    containerColor = SlateSurface
  )
}

// Conversation Parser
data class BoardroomDialogueLine(val sender: String, val text: String)

fun parseDialogueLines(transcript: String): List<BoardroomDialogueLine> {
  val lines = transcript.split("\n")
  val list = mutableListOf<BoardroomDialogueLine>()
  for (line in lines) {
    val clean = line.trim()
    if (clean.startsWith("**") && clean.contains("**:")) {
      val sender = clean.substringAfter("**").substringBefore("**").trim()
      val text = clean.substringAfter("**:").trim()
      if (sender.isNotEmpty() && text.isNotEmpty()) {
        list.add(BoardroomDialogueLine(sender, text))
      }
    } else if (clean.startsWith("**") && clean.contains(":**")) {
      // Alternate markdown bold alignment
      val sender = clean.substringAfter("**").substringBefore(":**").trim()
      val text = clean.substringAfter(":**").trim()
      if (sender.isNotEmpty() && text.isNotEmpty()) {
        list.add(BoardroomDialogueLine(sender, text))
      }
    } else if (clean.contains(":")) {
      // Plain colon formatting support
      val firstWord = clean.substringBefore(":")
      if (firstWord.length < 30 && firstWord.any { it.isUpperCase() }) {
        val sender = firstWord.trim()
        val text = clean.substringAfter(":").trim()
        if (sender.isNotEmpty() && text.isNotEmpty()) {
          list.add(BoardroomDialogueLine(sender, text))
        }
      }
    }
  }
  if (list.isEmpty() && transcript.isNotBlank()) {
    // Fallback: entire block is dialogue representation
    list.add(BoardroomDialogueLine("Secretary AI", transcript))
  }
  return list
}
