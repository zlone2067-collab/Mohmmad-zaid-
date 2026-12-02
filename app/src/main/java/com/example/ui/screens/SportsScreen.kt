package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.SportsMartialArts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.SchoolEntity
import com.example.data.local.SportAthleteEntity
import com.example.data.local.SportCompetitionEntity
import com.example.data.local.SportMatchEntity
import com.example.data.local.SportMedalEntity
import com.example.data.local.StudentEntity
import com.example.data.local.UserEntity
import com.example.domain.model.MedalType
import com.example.domain.model.SportType
import com.example.domain.model.UserRole
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GoldCrestBadge
import com.example.ui.components.GradientHeroCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.Bronze500
import com.example.ui.theme.Emerald100
import com.example.ui.theme.Emerald600
import com.example.ui.theme.Gold100
import com.example.ui.theme.Gold700
import com.example.ui.theme.Navy900
import com.example.ui.theme.PureWhite
import com.example.ui.theme.Silver500
import com.example.ui.theme.Sky100
import com.example.ui.theme.Sky600
import com.example.ui.theme.Violet100
import com.example.ui.theme.Violet600
import com.example.ui.theme.Violet700

@Composable
fun SportsScreen(
    currentUser: UserEntity,
    allSchools: List<SchoolEntity>,
    students: List<StudentEntity>,
    athletes: List<SportAthleteEntity>,
    competitions: List<SportCompetitionEntity>,
    matches: List<SportMatchEntity>,
    medals: List<SportMedalEntity>,
    allPlatformMedals: List<SportMedalEntity>,
    onRegisterAthlete: (StudentEntity?, String, SportType, Int, Double, String, String, String, String, String) -> Unit,
    onCreateCompetition: (String, SportType, String, String, String, String, String) -> Unit,
    onUpdateMatchScore: (SportMatchEntity, Int, Int, Boolean) -> Unit,
    onAwardMedal: (SportCompetitionEntity?, SportAthleteEntity, MedalType) -> Unit,
    onShareCertificatePdf: (SportAthleteEntity, SportMedalEntity?) -> Unit
) {
    var tabIndex by remember { mutableIntStateOf(0) }
    var showRegisterAthlete by remember { mutableStateOf(false) }
    var showCreateComp by remember { mutableStateOf(false) }
    var athleteForMedal by remember { mutableStateOf<SportAthleteEntity?>(null) }

    val canManage = currentUser.role == UserRole.SUPER_ADMIN ||
        currentUser.role == UserRole.SCHOOL_ADMIN ||
        currentUser.role == UserRole.PRINCIPAL ||
        currentUser.role == UserRole.TEACHER

    val schoolRankings = remember(allSchools, allPlatformMedals) {
        allSchools.map { sc ->
            val scMedals = allPlatformMedals.filter { it.schoolId == sc.id }
            val points = scMedals.sumOf {
                when (it.medalType) {
                    MedalType.GOLD -> 5
                    MedalType.SILVER -> 3
                    MedalType.BRONZE -> 2
                    MedalType.PARTICIPATION -> 1
                }
            }
            Triple(sc, scMedals, points)
        }.sortedByDescending { it.third }
    }

    Scaffold(
        floatingActionButton = {
            if (canManage && (tabIndex == 0 || tabIndex == 1)) {
                FloatingActionButton(
                    onClick = { if (tabIndex == 0) showRegisterAthlete = true else showCreateComp = true },
                    containerColor = Violet600,
                    contentColor = PureWhite,
                    modifier = Modifier.testTag("fab_sports_add")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add Sports Item")
                }
            }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)) {
            Spacer(modifier = Modifier.height(10.dp))
            TabRow(
                selectedTabIndex = tabIndex,
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.clip(RoundedCornerShape(14.dp))
            ) {
                Tab(selected = tabIndex == 0, onClick = { tabIndex = 0 }, text = { Text("Athletes (${athletes.size})") })
                Tab(selected = tabIndex == 1, onClick = { tabIndex = 1 }, text = { Text("Brackets (${competitions.size})") })
                Tab(selected = tabIndex == 2, onClick = { tabIndex = 2 }, text = { Text("Live (${matches.size})") })
                Tab(selected = tabIndex == 3, onClick = { tabIndex = 3 }, text = { Text("Medals (${medals.size})") })
            }
            Spacer(modifier = Modifier.height(10.dp))

            when (tabIndex) {
                0 -> {
                    if (athletes.isEmpty()) {
                        EmptyStateCard(Icons.Rounded.SportsMartialArts, "No Athletes Registered", "Register athletes for Karate, Taekwondo, Kho-Kho, Football, Cricket & more.")
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 84.dp)) {
                            items(athletes, key = { it.id }) { ath ->
                                val athMedal = medals.find { it.athleteId == ath.id }
                                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(ath.athleteName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                                Text("${ath.sport.label} • ${ath.ageCategory} • ${ath.weightCategory} (${ath.weightKg} kg)", style = MaterialTheme.typography.bodySmall, color = Violet700)
                                                Text("Team: ${ath.teamName} • Coach: ${ath.coachName} • ${ath.gender}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            if (athMedal != null) {
                                                GoldCrestBadge(athMedal.medalType.label)
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedButton(onClick = { onShareCertificatePdf(ath, athMedal) }) {
                                                Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(15.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Certificate PDF")
                                            }
                                            if (canManage) {
                                                OutlinedButton(onClick = { athleteForMedal = ath }) {
                                                    Icon(Icons.Rounded.EmojiEvents, contentDescription = null, modifier = Modifier.size(15.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("Award Medal")
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    if (competitions.isEmpty()) {
                        EmptyStateCard(Icons.Rounded.Groups, "No Competitions Scheduled", "Tap + to create a tournament with automatic draws and referee assignments.")
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 84.dp)) {
                            items(competitions, key = { it.id }) { comp ->
                                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Text(comp.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                            StatusPill(comp.sport.label, Violet100, Violet700)
                                        }
                                        Text("${comp.ageCategory} • ${comp.weightCategory} • Venue: ${comp.venue}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text("Date: ${comp.eventDateIso} • Referee: ${comp.refereeName}", style = MaterialTheme.typography.bodySmall)
                                        Surface(shape = RoundedCornerShape(10.dp), color = Gold100) {
                                            Text("Draw/Bracket: ${comp.bracketSummary}", style = MaterialTheme.typography.labelMedium, color = Gold700, modifier = Modifier.padding(10.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    if (matches.isEmpty()) {
                        EmptyStateCard(Icons.Rounded.EmojiEvents, "No Live Matches", "Create a competition to auto-generate live scoreboard fixtures.")
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
                            items(matches, key = { it.id }) { m ->
                                Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Text("${m.roundName} • ${m.matchTime}", style = MaterialTheme.typography.labelLarge, color = Violet700, fontWeight = FontWeight.Bold)
                                            StatusPill(
                                                text = m.status,
                                                containerColor = if (m.status == "Final") Emerald100 else Sky100,
                                                contentColor = if (m.status == "Final") Emerald600 else Sky600
                                            )
                                        }
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Text(m.participantA, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                            Text("${m.scoreA}  :  ${m.scoreB}", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = Navy900)
                                            Text(m.participantB, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                        }
                                        Text("Referee: ${m.refereeName}${if (m.winnerName.isNotBlank()) " • Winner: ${m.winnerName}" else ""}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        if (canManage && m.status != "Final") {
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                OutlinedButton(onClick = { onUpdateMatchScore(m, m.scoreA + 1, m.scoreB, false) }, modifier = Modifier.weight(1f)) {
                                                    Text("+1 ${m.participantA.take(8)}")
                                                }
                                                OutlinedButton(onClick = { onUpdateMatchScore(m, m.scoreA, m.scoreB + 1, false) }, modifier = Modifier.weight(1f)) {
                                                    Text("+1 ${m.participantB.take(8)}")
                                                }
                                                Button(
                                                    onClick = { onUpdateMatchScore(m, m.scoreA, m.scoreB, true) },
                                                    colors = ButtonDefaults.buttonColors(containerColor = Navy900),
                                                    modifier = Modifier.weight(1f)
                                                ) { Text("Finalize", color = PureWhite) }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                3 -> LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
                    item {
                        GradientHeroCard {
                            Text("Inter-School Sports Leaderboard", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Points: Gold = 5 • Silver = 3 • Bronze = 2 • Participation = 1", style = MaterialTheme.typography.bodySmall, color = PureWhite.copy(alpha = 0.85f))
                        }
                    }
                    items(schoolRankings, key = { it.first.id }) { (sc, scMedals, pts) ->
                        val g = scMedals.count { it.medalType == MedalType.GOLD }
                        val s = scMedals.count { it.medalType == MedalType.SILVER }
                        val b = scMedals.count { it.medalType == MedalType.BRONZE }
                        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${sc.name} (${sc.schoolCode})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text("Gold: $g  •  Silver: $s  •  Bronze: $b", style = MaterialTheme.typography.bodySmall, color = Violet700)
                                }
                                GoldCrestBadge("$pts pts")
                            }
                        }
                    }
                    items(medals, key = { it.id }) { md ->
                        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(md.athleteName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text("${md.sport.label} • ${md.competitionTitle}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                StatusPill(
                                    text = md.medalType.label,
                                    containerColor = Gold100,
                                    contentColor = when (md.medalType) {
                                        MedalType.GOLD -> Gold700
                                        MedalType.SILVER -> Silver500
                                        MedalType.BRONZE -> Bronze500
                                        MedalType.PARTICIPATION -> Violet700
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRegisterAthlete) {
        var selectedStudent by remember { mutableStateOf(students.firstOrNull()) }
        var name by remember { mutableStateOf(selectedStudent?.fullName ?: "") }
        var sport by remember { mutableStateOf(SportType.KARATE) }
        var age by remember { mutableStateOf("15") }
        var weight by remember { mutableStateOf("54.0") }
        var gender by remember { mutableStateOf("Boys") }
        var ageCat by remember { mutableStateOf("Under-17") }
        var weightCat by remember { mutableStateOf("-55 kg") }
        var team by remember { mutableStateOf("Horizon Dojo") }
        var coach by remember { mutableStateOf("Sensei Vikram") }

        AlertDialog(
            onDismissRequest = { showRegisterAthlete = false },
            title = { Text("Register Athlete") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SportType.entries.forEach { sp ->
                            FilterChip(selected = sport == sp, onClick = { sport = sp }, label = { Text(sp.label) })
                        }
                    }
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Athlete Name *") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = age, onValueChange = { age = it }, label = { Text("Age") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = weight, onValueChange = { weight = it }, label = { Text("Weight kg") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = ageCat, onValueChange = { ageCat = it }, label = { Text("Age Cat (U-17)") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = weightCat, onValueChange = { weightCat = it }, label = { Text("Weight Cat") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = gender, onValueChange = { gender = it }, label = { Text("Gender") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = team, onValueChange = { team = it }, label = { Text("Team / Dojo") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = coach, onValueChange = { coach = it }, label = { Text("Coach Name") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    onRegisterAthlete(selectedStudent, name, sport, age.toIntOrNull() ?: 15, weight.toDoubleOrNull() ?: 50.0, gender, ageCat, weightCat, team, coach)
                    showRegisterAthlete = false
                }) { Text("Register") }
            },
            dismissButton = { TextButton(onClick = { showRegisterAthlete = false }) { Text("Cancel") } }
        )
    }

    if (showCreateComp) {
        var title by remember { mutableStateOf("") }
        var sport by remember { mutableStateOf(SportType.TAEKWONDO) }
        var ageCat by remember { mutableStateOf("Under-17") }
        var weightCat by remember { mutableStateOf("-55 kg") }
        var venue by remember { mutableStateOf("Indoor Arena") }
        var date by remember { mutableStateOf("2026-12-21") }
        var referee by remember { mutableStateOf("Master Arjun Rao") }

        AlertDialog(
            onDismissRequest = { showCreateComp = false },
            title = { Text("Create Competition & Draws") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SportType.entries.forEach { sp ->
                            FilterChip(selected = sport == sp, onClick = { sport = sp }, label = { Text(sp.label) })
                        }
                    }
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Tournament Title *") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = ageCat, onValueChange = { ageCat = it }, label = { Text("Age Cat") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = weightCat, onValueChange = { weightCat = it }, label = { Text("Weight Cat") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = venue, onValueChange = { venue = it }, label = { Text("Venue") }, singleLine = true)
                    OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Date (YYYY-MM-DD)") }, singleLine = true)
                    OutlinedTextField(value = referee, onValueChange = { referee = it }, label = { Text("Referee Name") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    onCreateCompetition(title, sport, ageCat, weightCat, venue, date, referee)
                    showCreateComp = false
                }) { Text("Create & Draw") }
            },
            dismissButton = { TextButton(onClick = { showCreateComp = false }) { Text("Cancel") } }
        )
    }

    athleteForMedal?.let { ath ->
        var medalType by remember { mutableStateOf(MedalType.GOLD) }
        AlertDialog(
            onDismissRequest = { athleteForMedal = null },
            title = { Text("Award Medal to ${ath.athleteName}") },
            text = {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MedalType.entries.forEach { m ->
                        FilterChip(selected = medalType == m, onClick = { medalType = m }, label = { Text(m.label) })
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onAwardMedal(competitions.firstOrNull { it.sport == ath.sport }, ath, medalType)
                    athleteForMedal = null
                }) { Text("Award Medal") }
            },
            dismissButton = { TextButton(onClick = { athleteForMedal = null }) { Text("Cancel") } }
        )
    }
}
