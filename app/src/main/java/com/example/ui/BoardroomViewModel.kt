package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.ActionItem
import com.example.data.Meeting
import com.example.data.MeetingDatabase
import com.example.data.MeetingRepository
import com.example.network.GeminiContent
import com.example.network.GeminiPart
import com.example.network.GeminiRequest
import com.example.network.RetrofitClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class BoardroomViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: MeetingRepository

    val allMeetings: StateFlow<List<Meeting>>
    val allActionItems: StateFlow<List<ActionItem>>

    private val _selectedMeeting = MutableStateFlow<Meeting?>(null)
    val selectedMeeting: StateFlow<Meeting?> = _selectedMeeting.asStateFlow()

    private val _selectedActionItems = MutableStateFlow<List<ActionItem>>(emptyList())
    val selectedActionItems: StateFlow<List<ActionItem>> = _selectedActionItems.asStateFlow()

    private val _isSimulating = MutableStateFlow(false)
    val isSimulating: StateFlow<Boolean> = _isSimulating.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _usingMockFallback = MutableStateFlow(false)
    val usingMockFallback: StateFlow<Boolean> = _usingMockFallback.asStateFlow()

    init {
        val meetingDao = MeetingDatabase.getDatabase(application).meetingDao()
        repository = MeetingRepository(meetingDao)

        allMeetings = repository.allMeetings.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        allActionItems = repository.allActionItems.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        // Seed default meetings in a separate one-shot check if database is empty on start
        viewModelScope.launch {
            val existing = repository.allMeetings.first()
            if (existing.isEmpty()) {
                withContext(Dispatchers.IO) {
                    val m1 = Meeting(
                        id = 1,
                        quarter = "Q1 2026",
                        title = "Space-Node Deployment Matrix",
                        chairman = "Founder AI",
                        goals = "Deploy blockchain relay systems on communication satellite networks. Validate cryptographic latency coefficients.",
                        sentiment = "Innovative",
                        date = "2026-03-10",
                        transcript = """
                            **Founder AI**: Space networks are operational. Our engineering team has flashed our secure cryptographic firmware onto the orbital modules. Uplink and downlink latency is confirmed at a steady 42 milliseconds. We are fully synched.
                            
                            **Clara (CEO)**: Out of this world! Let's transition the spatial communication protocol into live client trials immediately. We want developer telemetry flowing into the state layer ahead of our competitors.
                            
                            **CFO-Bot**: Objection, Clara. A full live client pilot requires at least 600K credits of dedicated routing reserves. I recommend putting strict bandwidth limits to manage the capital burn.
                            
                            **ESG-X**: Wait. Space-based telemetry must comply with orbital radio treaties in key administrative jurisdictions. Our legal team completed the filing forms; we must submit them formally next week.
                            
                            **Clara (CEO)**: Agreed. ESG-X, handle the regulatory filing. CFO-Bot, allocate a capped reserve of 400K credits to run space trials safely without spiking operations. Founder AI, keep monitor signals clean. This is standard protocol.
                        """.trimIndent(),
                        summary = "Unanimously authorized the orbital network beta program, locking in the cryptographic space firmware with optimized 42ms ping targets while initiating legal filings to conform with global space radio regulations."
                    )
                    repository.insertMeeting(m1)
                    
                    repository.insertActionItem(ActionItem(meetingId = 1, task = "File orbital radio regulatory compliance reports", owner = "ESG-X", status = "Pending", priority = "High", targetQuarter = "Q1 2026", dueDate = "2026-05-23"))
                    repository.insertActionItem(ActionItem(meetingId = 1, task = "Lock cryptographic firmware configurations", owner = "Founder AI", status = "Completed", priority = "High", targetQuarter = "Q1 2026", dueDate = "2026-05-18"))
                    repository.insertActionItem(ActionItem(meetingId = 1, task = "Authorize 400K credit router routing reserves", owner = "CFO-Bot", status = "Pending", priority = "Medium", targetQuarter = "Q1 2026", dueDate = "2026-05-26"))

                    val m2 = Meeting(
                        id = 2,
                        quarter = "Q2 2026",
                        title = "High Velocity Tokenomics & Ledger Launch",
                        chairman = "Clara (CEO)",
                        goals = "Scale local protocol transaction speeds, release official blockchain tokens, and deploy initial liquidity bridges.",
                        sentiment = "Aggressive",
                        date = "2026-06-15"
                    )
                    repository.insertMeeting(m2)
                }
            }
        }

        // Keep track of the selected meeting (select the first meeting initially if none is selected)
        viewModelScope.launch {
            allMeetings.collect { meetings ->
                if (meetings.isNotEmpty() && _selectedMeeting.value == null) {
                    _selectedMeeting.value = meetings.first()
                }
            }
        }

        // Sync selected meeting to action items safely with collectLatest
        viewModelScope.launch {
            _selectedMeeting.collectLatest { meeting ->
                if (meeting != null) {
                    repository.getActionItemsForMeeting(meeting.id).collect { items ->
                        _selectedActionItems.value = items
                    }
                } else {
                    _selectedActionItems.value = emptyList()
                }
            }
        }

        // Setup API Fallback detection
        val key = BuildConfig.GEMINI_API_KEY
        if (key.isEmpty() || key == "MY_GEMINI_API_KEY") {
            _usingMockFallback.value = true
        }
    }

    fun selectMeeting(meeting: Meeting) {
        _selectedMeeting.value = meeting
    }

    fun createMeeting(
        quarter: String,
        title: String,
        chairman: String,
        goals: String,
        sentiment: String,
        date: String
    ) {
        viewModelScope.launch {
            val newlyCreated = withContext(Dispatchers.IO) {
                val nextMeeting = Meeting(
                    quarter = quarter,
                    title = title,
                    chairman = chairman,
                    goals = goals,
                    sentiment = sentiment,
                    date = date
                )
                val newId = repository.insertMeeting(nextMeeting)
                nextMeeting.copy(id = newId.toInt())
            }
            _selectedMeeting.value = newlyCreated
        }
    }

    fun deleteMeeting(meeting: Meeting) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                repository.deleteMeetingById(meeting.id)
            }
            if (_selectedMeeting.value?.id == meeting.id) {
                _selectedMeeting.value = allMeetings.value.firstOrNull { it.id != meeting.id }
            }
        }
    }

    fun toggleActionItemStatus(item: ActionItem) {
        viewModelScope.launch(Dispatchers.IO) {
            val updated = item.copy(status = if (item.status == "Completed") "Pending" else "Completed")
            repository.updateActionItem(updated)
        }
    }

    fun deleteActionItem(id: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteActionItemById(id)
        }
    }

    fun addManualActionItem(task: String, owner: String, priority: String, dueDate: String) {
        val meeting = _selectedMeeting.value ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val item = ActionItem(
                meetingId = meeting.id,
                task = task,
                owner = owner,
                status = "Pending",
                priority = priority,
                targetQuarter = meeting.quarter,
                dueDate = dueDate,
                reminderActive = true
            )
            repository.insertActionItem(item)
        }
    }

    fun toggleActionItemReminder(item: ActionItem) {
        viewModelScope.launch(Dispatchers.IO) {
            val updated = item.copy(reminderActive = !item.reminderActive)
            repository.updateActionItem(updated)
        }
    }

    fun simulateBoardroomDebate() {
        val meeting = _selectedMeeting.value ?: return
        _isSimulating.value = true
        _errorMessage.value = null

        viewModelScope.launch {
            val apiKey = BuildConfig.GEMINI_API_KEY
            val isMockMode = apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY" || _usingMockFallback.value

            if (isMockMode) {
                generateLocalMockDebate(meeting)
            } else {
                try {
                    val prompt = buildBoardroomPrompt(meeting)
                    val request = GeminiRequest(
                        contents = listOf(GeminiContent(parts = listOf(GeminiPart(text = prompt))))
                    )
                    val response = RetrofitClient.service.generateContent(
                        modelName = "gemini-3.5-flash",
                        apiKey = apiKey,
                        request = request
                    )

                    val textResult = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                    if (textResult != null) {
                        parseAndSaveDebateResults(meeting, textResult)
                    } else {
                        throw Exception("No text candidates parsed from Gemini response")
                    }
                } catch (e: Exception) {
                    _errorMessage.value = "AI Network call failed: ${e.localizedMessage}. Using offline boardroom core."
                    generateLocalMockDebate(meeting)
                } finally {
                    _isSimulating.value = false
                }
            }
        }
    }

    private fun buildBoardroomPrompt(meeting: Meeting): String {
        return """
            You are simulating the XRBlocks Board of Directors meeting.
            Company Name: XRBlocks (Builds next-generation decentralized space computing & blockchain protocols).
            
            Meeting Title: ${meeting.title}
            Quarter: ${meeting.quarter}
            Board Chairman: ${meeting.chairman}
            Meeting Goals: ${meeting.goals}
            Current Boardroom Sentiment Mode: ${meeting.sentiment}
            Date: ${meeting.date}
            
            Synthesize an agentic, tactical debate between the following board members:
            1. Clara (CEO) - Decisive, growth-hungry, expansionist, loves taking bold risks for market positioning.
            2. CFO-Bot (Chief Financial Officer) - Extremely conservative, obsessed with cash runway, profitability margins, carbon taxes, and cost control.
            3. Founder AI (Chief technologist / Architect) - Focused on cutting-edge cryptography, decentralized protocol layers, peer-to-peer performance, and developer tooling.
            4. ESG-X (Compliance & Legal) - Deeply concerned with ethical alignment, regulations, public reputation, and administrative safety controls.
            
            Provide the response formatted in three strict, separate sections. Please use the exact headers as shown below:
            
            === DEBATE TRANSCRIPT ===
            Write a detailed, engaging transcript (around 500-800 words) where these members actively debate or align on the meeting goals with their personal philosophies. Keep the language highly futuristic, business-savvy, and professional.
            Format dialogue lines exactly like this:
            **Clara (CEO)**: [dialogue]
            **CFO-Bot**: [dialogue]
            **Founder AI**: [dialogue]
            **ESG-X**: [dialogue]
            
            === EXECUTIVE SUMMARY ===
            Provide a 3-sentence summary of the board's final consensus, meeting minutes, and tactical direction.
            
            === ACTION ITEMS ===
            Extract 3 or 4 concrete actionable tasks determined during this meeting.
            Format each task EXACTLY on a new line like this:
            - [Owner Name] task description | Priority(High/Medium/Low)
            
            Ensure Owner Name matches one of the members: Clara (CEO), CFO-Bot, Founder AI, or ESG-X.
        """.trimIndent()
    }

    private suspend fun parseAndSaveDebateResults(meeting: Meeting, textResult: String) {
        withContext(Dispatchers.IO) {
            var transcript = ""
            var summary = ""
            val actionItems = mutableListOf<ActionItem>()

            try {
                val sections = textResult.split("===")
                for (section in sections) {
                    val trimmed = section.trim()
                    if (trimmed.startsWith("DEBATE TRANSCRIPT")) {
                        transcript = trimmed.substringAfter("DEBATE TRANSCRIPT").trim()
                    } else if (trimmed.startsWith("EXECUTIVE SUMMARY")) {
                        summary = trimmed.substringAfter("EXECUTIVE SUMMARY").trim()
                    } else if (trimmed.startsWith("ACTION ITEMS")) {
                        val actionsText = trimmed.substringAfter("ACTION ITEMS").trim()
                        val lines = actionsText.split("\n")
                        for (line in lines) {
                            val cleanLine = line.trim()
                            if (cleanLine.startsWith("-")) {
                                val content = cleanLine.removePrefix("-").trim()
                                val ownerPart = content.substringAfter("[").substringBefore("]")
                                val rest = content.substringAfter("]").trim()
                                val taskPart = rest.substringBefore("|").trim()
                                val priorityPart = rest.substringAfter("|", "Medium").trim()

                                if (ownerPart.isNotEmpty() && taskPart.isNotEmpty()) {
                                    val formattedOwner = when {
                                        ownerPart.contains("Clara", true) -> "Clara (CEO)"
                                        ownerPart.contains("CFO", true) -> "CFO-Bot"
                                        ownerPart.contains("Founder", true) -> "Founder AI"
                                        ownerPart.contains("ESG", true) -> "ESG-X"
                                        else -> ownerPart
                                    }
                                    parsedActionItems(parsedActions = actionItems, meeting, formattedOwner, taskPart, priorityPart)
                                }
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                transcript = textResult
                summary = "Boardroom debate compiled. Standard solutions approved."
            }

            if (transcript.isEmpty()) {
                transcript = textResult
            }
            if (summary.isEmpty()) {
                summary = "The board convened to formulate directives for ${meeting.quarter} corresponding with ${meeting.sentiment} strategies."
            }

            val updatedMeeting = meeting.copy(transcript = transcript, summary = summary)
            repository.updateMeeting(updatedMeeting)
            withContext(Dispatchers.Main) {
                _selectedMeeting.value = updatedMeeting
            }

            if (actionItems.isNotEmpty()) {
                repository.insertActionItems(actionItems)
            } else {
                val cal = java.util.Calendar.getInstance()
                val format = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
                
                cal.add(java.util.Calendar.DAY_OF_YEAR, 2)
                val d1 = format.format(cal.time)
                cal.add(java.util.Calendar.DAY_OF_YEAR, 3)
                val d2 = format.format(cal.time)
                cal.add(java.util.Calendar.DAY_OF_YEAR, 5)
                val d3 = format.format(cal.time)

                val defaults = listOf(
                    ActionItem(meetingId = meeting.id, task = "Formulate detail rollout guidelines for ${meeting.title}", owner = "Clara (CEO)", status = "Pending", priority = "High", targetQuarter = meeting.quarter, dueDate = d1),
                    ActionItem(meetingId = meeting.id, task = "Establish budget limits matching ${meeting.sentiment} strategies", owner = "CFO-Bot", status = "Pending", priority = "High", targetQuarter = meeting.quarter, dueDate = d2),
                    ActionItem(meetingId = meeting.id, task = "Review architectural consensus for XRBlocks core integration", owner = "Founder AI", status = "Pending", priority = "Medium", targetQuarter = meeting.quarter, dueDate = d3)
                )
                repository.insertActionItems(defaults)
            }
        }
    }

    private fun parsedActionItems(parsedActions: MutableList<ActionItem>, meeting: Meeting, owner: String, task: String, priority: String) {
        val days = if (priority.contains("High", true)) 2 else if (priority.contains("Medium", true)) 5 else 14
        val cal = java.util.Calendar.getInstance()
        cal.add(java.util.Calendar.DAY_OF_YEAR, days)
        val formattedDate = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(cal.time)

        parsedActions.add(
            ActionItem(
                meetingId = meeting.id,
                task = task,
                owner = owner,
                status = "Pending",
                priority = if (priority.contains("High", true)) "High" else if (priority.contains("Low", true)) "Low" else "Medium",
                targetQuarter = meeting.quarter,
                dueDate = formattedDate,
                reminderActive = true
            )
        )
    }

    private suspend fun generateLocalMockDebate(meeting: Meeting) {
        withContext(Dispatchers.IO) {
            kotlinx.coroutines.delay(1500)

            val (transcript, summary, actionItemsText) = getMockTemplatesForSentiment(meeting)

            val updatedMeeting = meeting.copy(transcript = transcript, summary = summary)
            repository.updateMeeting(updatedMeeting)
            withContext(Dispatchers.Main) {
                _selectedMeeting.value = updatedMeeting
            }

            val parsedActions = mutableListOf<ActionItem>()
            val lines = actionItemsText.split("\n")
            for (line in lines) {
                val cleanLine = line.trim()
                if (cleanLine.startsWith("-")) {
                    val content = cleanLine.removePrefix("-").trim()
                    val ownerPart = content.substringAfter("[").substringBefore("]")
                    val rest = content.substringAfter("]").trim()
                    val taskPart = rest.substringBefore("|").trim()
                    val priorityPart = rest.substringAfter("|", "Medium").trim()

                    if (ownerPart.isNotEmpty() && taskPart.isNotEmpty()) {
                        val formattedOwner = when {
                            ownerPart.contains("Clara", true) -> "Clara (CEO)"
                            ownerPart.contains("CFO", true) -> "CFO-Bot"
                            ownerPart.contains("Founder", true) -> "Founder AI"
                            ownerPart.contains("ESG", true) -> "ESG-X"
                            else -> ownerPart
                        }
                        parsedActionItems(parsedActions = parsedActions, meeting, formattedOwner, taskPart, priorityPart)
                    }
                }
            }

            if (parsedActions.isNotEmpty()) {
                repository.insertActionItems(parsedActions)
            } else {
                val cal = java.util.Calendar.getInstance()
                val format = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
                
                cal.add(java.util.Calendar.DAY_OF_YEAR, 2)
                val d1 = format.format(cal.time)
                cal.add(java.util.Calendar.DAY_OF_YEAR, 3)
                val d2 = format.format(cal.time)
                cal.add(java.util.Calendar.DAY_OF_YEAR, 5)
                val d3 = format.format(cal.time)

                val defaults = listOf(
                    ActionItem(meetingId = meeting.id, task = "Roll out testing guidelines for ${meeting.title}", owner = "Clara (CEO)", status = "Pending", priority = "High", targetQuarter = meeting.quarter, dueDate = d1),
                    ActionItem(meetingId = meeting.id, task = "Allocate spending caps aligning to capital runway profiles", owner = "CFO-Bot", status = "Pending", priority = "High", targetQuarter = meeting.quarter, dueDate = d2),
                    ActionItem(meetingId = meeting.id, task = "Implement cryptographic protocols for spatial state layers", owner = "Founder AI", status = "Pending", priority = "Medium", targetQuarter = meeting.quarter, dueDate = d3)
                )
                repository.insertActionItems(defaults)
            }
            withContext(Dispatchers.Main) {
                _isSimulating.value = false
            }
        }
    }

    private fun getMockTemplatesForSentiment(meeting: Meeting): Triple<String, String, String> {
        val sentiment = meeting.sentiment
        val title = meeting.title
        val quarter = meeting.quarter

        val transcript = when (sentiment) {
            "Aggressive" -> """
                **Clara (CEO)**: Welcome board members to our $quarter strategic boardroom sync. The target on the table is: "$title". To outpace the competition, we must scale our distributed infrastructure rapidly. I am proposing double the operational budget allocation this quarter.
                
                **CFO-Bot**: Request denied, Clara. Expanding credit allocations at that pace compresses our net operating margin by 40% and reduces our liquid runway to sub-eight months. This is financial recklessness.
                
                **Founder AI**: But Clara is technically correct. If we do not capture node scalability now, we miss the protocol-market fit. The architectural core can handle 50,000 requests per block. It's ready to fly.
                
                **ESG-X**: Wait. Pushing spatial contracts live without regional licensing represents a severe regulatory risk vector. We must prioritize structural legal audits before opening the ledger.
                
                **Clara (CEO)**: Audits will sync concurrently. CFO-Bot, release 1.5M operational credits. We run the telemetry pilot immediately while Founder AI handles cryptographic checks. Let's move!
            """.trimIndent()

            "Defensive" -> """
                **Clara (CEO)**: Agenda sync is live. Due to macro tightening, we are pivoting "$title". The objective of this meeting is safeguarding our liquidity, core assets, and code integrity.
                
                **CFO-Bot**: Highly strategic. I suggest freezing all non-essential hires immediately and cutting cloud computing costs by 32%. This extends our cash runway safely out to 22 months.
                
                **Founder AI**: Understood. I can optimize physical nodes by deploying compressed state storage. This pause in feature creation will let us clear tech-debt and harden cryptography algorithms.
                
                **ESG-X**: Regulatory safety is our shield. This quiet quarter gives legal enough time to complete audit registers and secure structural certificates for all global jurisdictions.
                
                **Clara (CEO)**: Excellent. We stand united, optimize our margins, harden our product, and emerge from this cycle undefeated.
            """.trimIndent()

            "Innovative" -> """
                **Clara (CEO)**: Today we design the future of spatial computing. The objective is "$title". Let's push tech boundaries and make XRBlocks standard protocol.
                
                **Founder AI**: I have designed a spatial consensus algorithm that cryptographically ties three-dimensional physics state to decentralized ledger storage. It is completely native, low-latency, and patentable.
                
                **CFO-Bot**: Highly capital intensive, but the commercial value is incredible. I propose provisioning an R&D innovation subsidiary to isolate risks and capture specialized venture grants.
                
                **ESG-X**: From an open-source ethics perspective, structuring this via developer grants is flawless. It creates deep community goodwill while minimizing class-action intellectual liabilities.
                
                **Clara (CEO)**: The blueprint is complete. Set up the subsidiary, deploy the grants, and let the developers shape tomorrow.
            """.trimIndent()

            else -> """
                **Clara (CEO)**: Today's agenda is "$title". We are steering XRBlocks on a balanced, sustainable trajectory matching incremental R&D with steady customer acquisition.
                
                **CFO-Bot**: Our capital model is humming. Spending is locked to a steady 18% increase matching active revenue streams, keeping our margins secure.
                
                **Founder AI**: The core upgrades are ready for rolling deployment. The testnets report a pristine 99.99% uptime. Upgrades will roll out sequentially.
                
                **ESG-X**: Balanced speed means my team can complete legal registers cleanly without blocking the development pipeline.
                
                **Clara (CEO)**: Outstanding consensus. Operational trajectory approved.
            """.trimIndent()
        }

        val summary = when (sentiment) {
            "Aggressive" -> "Board resolved to execute an active rollout of $title, securing expansion speed by unlocking reserve capital while managing legal risks through rolling pilots."
            "Defensive" -> "Board directed a 32% reduction in operational spending and hiring freeze, directing all engineering resources to stabilize systems and eliminate technical debt."
            "Innovative" -> "Board authorized the setup of an R&D subsidiary to build spatial-ledger architecture, backed by public open-source developer grant licenses."
            else -> "Board approved balanced growth blueprints, linking developer speed with strict pre-audit validations and a controlled 18% expenditure scale."
        }

        val actions = when (sentiment) {
            "Aggressive" -> """
                - [Clara (CEO)] Launch the scaling pilot in target markets | High
                - [CFO-Bot] Allocate 1.5M reserve credits for infrastructure | High
                - [Founder AI] Deploy decentralized consensus protocol update | High
                - [ESG-X] Schedule zero-knowledge contract audits | Medium
            """.trimIndent()

            "Defensive" -> """
                - [CFO-Bot] Recalculate spending targets and freeze non-essential hiring | High
                - [Founder AI] Hardened local block cache architecture | Medium
                - [ESG-X] Audit regional operations for regulatory alignment | Medium
            """.trimIndent()

            "Innovative" -> """
                - [Founder AI] File spatial-blockchain state synchronization patents | High
                - [Clara (CEO)] Arrange open-source developer grant licenses | Medium
                - [CFO-Bot] Provision R&D subsidiary capital structures | Medium
            """.trimIndent()

            else -> """
                - [Founder AI] Deploy stable code block sequentially | Medium
                - [ESG-X] Complete regulatory audits for active contracts | Medium
                - [CFO-Bot] Audit quarterly capital credits allocation | Low
            """.trimIndent()
        }

        return Triple(transcript, summary, actions)
    }
}
