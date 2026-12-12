package com.example.a8319schedule

import android.content.Intent
import android.widget.Toast
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import kotlin.math.abs
import kotlin.math.roundToInt
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.a8319schedule.data.ScheduleSettingsManager
import com.example.a8319schedule.ui.components.AppBackgroundLayer
import com.example.a8319schedule.ui.components.AppLoadingState
import com.example.a8319schedule.ui.components.ChaoxingPageTransition
import com.example.a8319schedule.ui.components.CurrentUpdateAnnouncement
import com.example.a8319schedule.ui.components.UpdateAnnouncementDialog
import com.example.a8319schedule.ui.components.UpdateAnnouncementManager
import com.example.a8319schedule.ui.components.WaterLensState
import com.example.a8319schedule.ui.components.WaterRefractionHost
import com.example.a8319schedule.data.ChaoxingAuth
import com.example.a8319schedule.data.CxCourseItem
import com.example.a8319schedule.data.CxCourseDetail
import com.example.a8319schedule.data.ChaoxingAppWorkParser
import com.example.a8319schedule.data.ChaoxingExamParser
import com.example.a8319schedule.data.MaterialLevel
import com.example.a8319schedule.data.CxExamItem
import com.example.a8319schedule.data.CxKnowledge
import com.example.a8319schedule.data.CxWorkItem
import com.example.a8319schedule.data.ChaoxingService
import com.example.a8319schedule.ui.screens.AddEditCourseScreen
import com.example.a8319schedule.ui.screens.EditThisWeekCourseScreen
import com.example.a8319schedule.ui.screens.ImportScreen
import com.example.a8319schedule.ui.screens.ScheduleScreen
import com.example.a8319schedule.ui.screens.ScheduleSettingsScreen
import com.example.a8319schedule.ui.screens.SettingsHubScreen
import com.example.a8319schedule.ui.screens.AppearanceSettingsScreen
import com.example.a8319schedule.ui.screens.ScheduleListScreen
import com.example.a8319schedule.ui.screens.MyScreen
import com.example.a8319schedule.ui.screens.ChaoxingScreen
import com.example.a8319schedule.ui.screens.ChaoxingLoginScreen
import com.example.a8319schedule.ui.screens.ChaoxingWebScreen
import com.example.a8319schedule.ui.screens.QrScannerScreen
import com.example.a8319schedule.ui.screens.ChaoxingCourseScreen
import com.example.a8319schedule.ui.screens.ChaoxingCourseHubScreen
import com.example.a8319schedule.ui.screens.ChaoxingMaterialScreen
import com.example.a8319schedule.ui.screens.ChaoxingCourseListScreen
import com.example.a8319schedule.ui.screens.ChaoxingExamScreen
import com.example.a8319schedule.ui.screens.ChaoxingWorkScreen
import com.example.a8319schedule.ui.screens.ChaoxingUnitScreen
import com.example.a8319schedule.ui.screens.WidgetSettingsScreen
import com.example.a8319schedule.ui.screens.NotificationSettingsScreen
import com.example.a8319schedule.ui.screens.ExportScreen
import com.example.a8319schedule.ui.screens.AISettingsScreen
import com.example.a8319schedule.ui.screens.AIChatScreen
import com.example.a8319schedule.ui.screens.AIVisionImportScreen
import com.example.a8319schedule.ui.screens.ExamListScreen
import com.example.a8319schedule.ui.screens.TrainingPlanScreen
import com.example.a8319schedule.ui.screens.ScoreListScreen
import com.example.a8319schedule.ui.screens.ShareCodeScreen
import com.example.a8319schedule.ui.screens.UpdateAnnouncementHistoryScreen
import com.example.a8319schedule.ui.screens.UpdateOtherInfoScreen
import com.example.a8319schedule.ui.components.CourseDetailDialog
import com.example.a8319schedule.ui.theme.AppThemeManager
import com.example.a8319schedule.ui.theme._8319ScheduleTheme
import com.example.a8319schedule.viewmodel.CourseViewModel
import com.example.a8319schedule.viewmodel.ScheduleViewModel
import com.example.a8319schedule.viewmodel.ExamViewModel
import com.example.a8319schedule.viewmodel.TrainingPlanViewModel
import com.example.a8319schedule.viewmodel.AIChatViewModel
import com.example.a8319schedule.data.CacheCleaner
import com.example.a8319schedule.data.UpdateManager
import com.example.a8319schedule.data.CourseDatabase
import com.example.a8319schedule.data.Course
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.*
import top.yukonga.miuix.kmp.utils.*
import com.example.a8319schedule.ui.components.AppText
import com.example.a8319schedule.ui.theme.AppMotion

class MainActivity : ComponentActivity() {

    /** 通知栏「作业」按钮：打开后直接进入作业汇总 */
    val openWorksRequest = mutableStateOf(false)

    fun consumeOpenWorksRequest() {
        openWorksRequest.value = false
    }

    companion object {
        const val EXTRA_OPEN_WORKS = "open_works"
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        openWorksRequest.value =
            intent?.getBooleanExtra(EXTRA_OPEN_WORKS, false) == true
        
        enableEdgeToEdge()
        
        AppLifecycleListener.initialize(this)
        
        // 冷启动把已保存的学习通 cookie 写回 CookieManager，
        // 保证 WebView 与 OkHttp 都处于已登录状态
        runCatching { ChaoxingAuth.restoreToCookieManager(this) }
        
        // 注册数据库变更观察者，课程数据变化时自动刷新小部件
        CourseDataObserver.getInstanceAndRegister(applicationContext)

        // 启动时重排通知闹钟，让上课实时通知在今天/明天都能准时触发
        CourseAlarmScheduler.rescheduleAll(this)
        
        setContent {
            _8319ScheduleTheme {
                ScheduleApp()
            }
        }

        lifecycleScope.launch(Dispatchers.IO) {
            runCatching {
                CacheCleaner.runDailyCleanupIfNeeded(this@MainActivity)
            }
            runCatching {
                UpdateManager.autoCheckIfNeeded(this@MainActivity)
            }
        }
    }
    
    override fun onStart() {
        super.onStart()
    }
    
    override fun onResume() {
        super.onResume()
        // 应用恢复时刷新小部件，确保显示最新课程数据
        ScheduleWidgetProvider.forceUpdateAllWidgets(applicationContext)
        // 对齐上课实时通知：正在上课则发布/更新，否则撤下
        CourseLiveUpdateManager.refresh(applicationContext)
    }
    
    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent?.getBooleanExtra(EXTRA_OPEN_WORKS, false) == true) {
            openWorksRequest.value = true
        }
    }
    
    override fun finish() {
        super.finish()
        overridePendingTransition(0, 0)
    }
}

@Composable
fun ScheduleApp() {
    val viewModel: CourseViewModel = viewModel()
    val scheduleViewModel: ScheduleViewModel = viewModel()
    val aiChatViewModel: AIChatViewModel = viewModel()
    val examViewModel: ExamViewModel = viewModel()
    val trainingPlanViewModel: TrainingPlanViewModel = viewModel()
    val context = LocalContext.current
    val settingsManager = remember { ScheduleSettingsManager(context) }
    val scope = rememberCoroutineScope()
    val themeSettings by AppThemeManager.settings.collectAsState()
    var showUpdateAnnouncement by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        showUpdateAnnouncement = UpdateAnnouncementManager.shouldShow(context)
    }
    
    val currentWeek by viewModel.currentWeek.collectAsState()
    val activeScheduleId by scheduleViewModel.activeScheduleId.collectAsState()
    
    LaunchedEffect(activeScheduleId) {
        viewModel.setActiveScheduleId(activeScheduleId)
    }
    
    var showAddEditScreen by remember { mutableStateOf(false) }
    var editingCourseId by remember { mutableStateOf<Long?>(null) }
    var showImportScreen by remember { mutableStateOf(false) }
    var showSettingsHub by remember { mutableStateOf(false) }
    var showAnnouncementHistory by remember { mutableStateOf(false) }
    var showAppearanceSettings by remember { mutableStateOf(false) }
    var showSettingsScreen by remember { mutableStateOf(false) }
    var showWidgetSettings by remember { mutableStateOf(false) }
    var showNotificationSettings by remember { mutableStateOf(false) }
    var showExportScreen by remember { mutableStateOf(false) }
    var showScheduleListScreen by remember { mutableStateOf(false) }
    var showAISettingsScreen by remember { mutableStateOf(false) }
    var showAIChatScreen by remember { mutableStateOf(false) }
    var showAIVisionImportScreen by remember { mutableStateOf(false) }
    var showShareCodeScreen by remember { mutableStateOf(false) }
    var showExamListScreen by remember { mutableStateOf(false) }
    var showTrainingPlanScreen by remember { mutableStateOf(false) }
    var showScoreListScreen by remember { mutableStateOf(false) }
    var showUpdateOtherInfoScreen by remember { mutableStateOf(false) }

    var isFromMyScreen by remember { mutableStateOf(false) }
    
    // 当前底部导航：0 课表 / 1 学习通 / 2 我的
    var currentTab by remember { mutableStateOf(0) }
    // tab 切换方向：true=向右前进（旧页左出），false=返回（旧页右出）
    var tabTransitionForward by remember { mutableStateOf(true) }
    var showMyScreen by remember { mutableStateOf(false) }
    var showChaoxingScreen by remember { mutableStateOf(false) }
    
    var isColdStart by remember { mutableStateOf(true) }
    
    var showCourseDetailDialog by remember { mutableStateOf(false) }
    var detailCourseId by remember { mutableStateOf<Long?>(null) }
    
    var showEditCourseScreen by remember { mutableStateOf(false) }
    var editCourseId by remember { mutableStateOf<Long?>(null) }
    var editCourseInstanceId by remember { mutableStateOf<String?>(null) }
    var editCourseWeekNumber by remember { mutableStateOf(1) }
    
    val backDispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
    val activity = LocalContext.current as MainActivity
    
    // 学习通登录态：从加密存储读出，避免首帧同步解密拖慢启动
    var isChaoxingLoggedIn by remember { mutableStateOf(false) }
    var showChaoxingLogin by remember { mutableStateOf(false) }
    var openWebUrl by remember { mutableStateOf<String?>(null) }
    var openWebTitle by remember { mutableStateOf("") }
    var webLoading by remember { mutableStateOf(false) }
    var showQrScanner by remember { mutableStateOf(false) }
    var openCourse by remember { mutableStateOf<CxCourseItem?>(null) }
    var openUnit by remember { mutableStateOf<Triple<CxCourseItem, CxCourseDetail, CxKnowledge>?>(null) }
    var unitInjectJs by remember { mutableStateOf<String?>(null) }
    var openWorks by remember { mutableStateOf<List<Pair<String, CxWorkItem>>?>(null) }
    var worksTitle by remember { mutableStateOf("作业") }
    var courseList by remember { mutableStateOf<List<CxCourseItem>>(emptyList()) }
    var showCourseList by remember { mutableStateOf(false) }
    var openExams by remember { mutableStateOf<List<CxExamItem>?>(null) }
    var showCourseHub by remember { mutableStateOf(false) }
    var courseEnc by remember { mutableStateOf<String?>(null) }
    var materialStack by remember { mutableStateOf<List<MaterialLevel>>(emptyList()) }
    var materialsLoading by remember { mutableStateOf(false) }
    // 课程页的来源：true = 从课程列表进，返回时应该回到列表而不是课表
    var courseFromList by remember { mutableStateOf(false) }
    var worksLoading by remember { mutableStateOf(false) }
    var worksRequestToken by remember { mutableStateOf(0) }
    var examsLoading by remember { mutableStateOf(false) }
    var examsRequestToken by remember { mutableStateOf(0) }
    var materialRequestToken by remember { mutableStateOf(0) }

    // 作业汇总：首页入口与通知栏「作业」按钮共用
    val openAllWorksSummary: () -> Unit = {
        if (!worksLoading) {
            currentTab = 1
            showChaoxingScreen = true
            worksTitle = "作业"
            openWorks = emptyList()
            worksLoading = true
            val token = ++worksRequestToken
            scope.launch {
                val list = runCatching {
                    val courses = ChaoxingService.fetchCourses(activity)
                    ChaoxingService.syncAllWorks(courses, "")
                }.getOrDefault(emptyList())
                if (token == worksRequestToken && openWorks != null) {
                    openWorks = ChaoxingAppWorkParser.sortForDisplay(list)
                }
                worksLoading = false
            }
        }
    }

    val openWorksRequested by activity.openWorksRequest
    LaunchedEffect(openWorksRequested) {
        if (openWorksRequested) {
            activity.consumeOpenWorksRequest()
            openAllWorksSummary()
        }
    }

    // 统一资料入口：原生列表，课程页顶栏与课程中间页共用
    val openMaterialsNative: (CxCourseItem) -> Unit = { c ->
        val e = ChaoxingService.courseLevelEnc(c.courseId).ifBlank { courseEnc.orEmpty() }
        if (e.isBlank()) {
            Toast.makeText(activity, "课程登录态已失效，请重新进入课程", Toast.LENGTH_SHORT).show()
        } else if (!materialsLoading) {
            showCourseHub = false
            materialsLoading = true
            materialStack = emptyList()
            val token = ++materialRequestToken
            scope.launch {
                val list = runCatching {
                    ChaoxingService.fetchMaterials(c.courseId, c.clazzId, c.cpi, e)
                }.getOrDefault(emptyList())
                if (token == materialRequestToken && materialsLoading) {
                    materialStack = listOf(MaterialLevel(title = c.name, items = list))
                }
                materialsLoading = false
            }
        }
    }

    LaunchedEffect(Unit) {
        isChaoxingLoggedIn = ChaoxingAuth.isLoggedIn(activity)
        // 固定简体中文：WebView 的默认 Accept-Language 取自系统 Locale
        java.util.Locale.setDefault(java.util.Locale.SIMPLIFIED_CHINESE)
    }
    
    // HyperOS 风格的动画规格
    val hyperOSEnterTransition = slideInHorizontally(
        initialOffsetX = { it },
        animationSpec = AppMotion.enter()
    )
    
    val hyperOSExitTransition = slideOutHorizontally(
        targetOffsetX = { it },
        animationSpec = AppMotion.exit()
    )
    
    // 扫码结果：优先当完整 URL 用，其次从内容里提取 enc 拼签到接口
    val onScanResult: (String) -> Unit = { raw ->
        showQrScanner = false
        val text = raw.trim()
        val url = when {
            text.startsWith("http", ignoreCase = true) -> text
            text.contains("enc=") -> {
                val enc = Regex("""enc=([^&\s]+)""").find(text)?.groupValues?.getOrNull(1)
                if (enc.isNullOrBlank()) null
                else "https://mobilelearn.chaoxing.com/pptSign/stuSignajax?enc=" + enc
            }
            else -> null
        }
        if (url != null) {
            Toast.makeText(activity, "已识别签到码，正在打开…", Toast.LENGTH_SHORT).show()
            openWebTitle = "签到"
            openWebUrl = url
            webLoading = false
        } else {
            Toast.makeText(activity, "未识别的二维码：不是学习通签到码", Toast.LENGTH_SHORT).show()
        }
    }

    val backCallback = remember {
        object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                when {
                    showCourseDetailDialog -> {
                        showCourseDetailDialog = false
                        detailCourseId = null
                    }
                    showEditCourseScreen -> {
                        showEditCourseScreen = false
                        editCourseId = null
                        editCourseInstanceId = null
                    }
                    showAddEditScreen -> {
                        showAddEditScreen = false
                    }
                    showImportScreen -> {
                        showImportScreen = false
                    }
                    showWidgetSettings -> {
                        showWidgetSettings = false
                    }
                    showNotificationSettings -> {
                        showNotificationSettings = false
                    }
                    showExportScreen -> {
                        showExportScreen = false
                    }
                    showSettingsScreen -> {
                        showSettingsScreen = false
                    }
                    showScheduleListScreen -> {
                        showScheduleListScreen = false
                    }
                    showAISettingsScreen -> {
                        showAISettingsScreen = false
                    }
                    showAppearanceSettings -> {
                        showAppearanceSettings = false
                    }
                    showAnnouncementHistory -> {
                        showAnnouncementHistory = false
                    }
                    showSettingsHub -> {
                        showSettingsHub = false
                    }
                    showAIChatScreen -> {
                        showAIChatScreen = false
                    }
                    showAIVisionImportScreen -> {
                        showAIVisionImportScreen = false
                    }
                    showShareCodeScreen -> {
                        showShareCodeScreen = false
                    }
                    showExamListScreen -> {
                        showExamListScreen = false
                    }
                    showTrainingPlanScreen -> {
                        showTrainingPlanScreen = false
                    }
                    showScoreListScreen -> {
                        showScoreListScreen = false
                    }
                    showUpdateOtherInfoScreen -> {
                        showUpdateOtherInfoScreen = false
                    }
                    showQrScanner -> {
                        showQrScanner = false
                    }
                    showChaoxingLogin -> {
                        showChaoxingLogin = false
                    }
                    showChaoxingScreen -> {
                        tabTransitionForward = false
                        showChaoxingScreen = false
                        currentTab = 0
                    }
                    showMyScreen -> {
                        tabTransitionForward = false
                        showMyScreen = false
                        currentTab = 0
                    }
                    else -> {
                        activity.finish()
                    }
                }
            }
        }
    }
    
    DisposableEffect(backDispatcher) {
        backDispatcher?.addCallback(backCallback)
        onDispose {
            backCallback.remove()
        }
    }
    
    LaunchedEffect(showAddEditScreen, showEditCourseScreen, showImportScreen, showSettingsHub, showAnnouncementHistory, showAppearanceSettings, showSettingsScreen, showWidgetSettings, showNotificationSettings, showExportScreen, showScheduleListScreen, showCourseDetailDialog, showMyScreen, showChaoxingScreen, showAISettingsScreen, showAIChatScreen, showAIVisionImportScreen, showShareCodeScreen, showExamListScreen, showTrainingPlanScreen, showScoreListScreen, showUpdateOtherInfoScreen) {
        backCallback.isEnabled = true
    }
    
    val secondaryOverlayOpen = showAddEditScreen || showEditCourseScreen ||
        showImportScreen || showSettingsHub || showAnnouncementHistory || showAppearanceSettings ||
        showSettingsScreen || showWidgetSettings || showNotificationSettings ||
        showExportScreen || showScheduleListScreen || showAISettingsScreen ||
        showAIChatScreen || showAIVisionImportScreen || showShareCodeScreen || showExamListScreen ||
        showTrainingPlanScreen || showScoreListScreen || showUpdateOtherInfoScreen ||
        showChaoxingLogin || showQrScanner || openWebUrl != null ||
        openCourse != null || openUnit != null || showCourseHub ||
        showCourseList || openWorks != null || openExams != null

    WaterRefractionHost(
        enabled = themeSettings.waterRefraction,
        intensity = themeSettings.waterIntensity,
        rainEnabled = themeSettings.waterRefraction &&
            currentTab == 0 && !showMyScreen && !showChaoxingScreen,
        modifier = Modifier.fillMaxSize()
    ) {
    Box(modifier = Modifier.fillMaxSize()) {
        AppBackgroundLayer()

        val density = LocalDensity.current
        val screenWidthPx = with(density) {
            LocalConfiguration.current.screenWidthDp.dp.roundToPx()
        }
        val tabLayerOffset by animateIntAsState(
            targetValue = if (secondaryOverlayOpen) -screenWidthPx else 0,
            animationSpec = AppMotion.enter(),
            label = "tabLayerPush"
        )
        // 恢复原来的左右切换：旧页左移，新页从右进入；返回时反向
        val scheduleOffsetPx by animateIntAsState(
            targetValue = if (showMyScreen || showChaoxingScreen) -screenWidthPx else 0,
            animationSpec = AppMotion.enter(),
            label = "scheduleOffset"
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .offset { IntOffset(tabLayerOffset, 0) }
        ) {
            // 主内容区域
            Box(modifier = Modifier.weight(1f)) {
                // 课表界面
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .offset { IntOffset(scheduleOffsetPx, 0) }
                ) {
                    ScheduleScreen(
                        key = "schedule_screen",
                        viewModel = viewModel,
                        scheduleViewModel = scheduleViewModel,
                        isColdStart = isColdStart,
                        onColdStartHandled = { isColdStart = false },
                        onAddCourse = {
                            editingCourseId = null
                            showAddEditScreen = true
                        },
                        onEditCourse = { courseId, _ ->
                            detailCourseId = courseId
                            showCourseDetailDialog = true
                        },
                        onFullEditCourse = { courseId ->
                            editingCourseId = courseId
                            showAddEditScreen = true
                        }
                    )
                }
            }
        }
        
        // 扫码签到页
        if (showQrScanner) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(8f)
            ) {
                QrScannerScreen(
                    onResult = onScanResult,
                    onBack = { showQrScanner = false }
                )
            }
        }

        // 课程功能中间页与资料页共用当前课程
        val hubCourse = openCourse

        // 资料列表页（原生，栈式：文件夹逐层下钻，返回逐层退出）
        val level = materialStack.lastOrNull()
        ChaoxingPageTransition(
            visible = level != null || materialsLoading,
            zIndex = 9f
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surface)
            ) {
                ChaoxingMaterialScreen(
                    courseName = level?.title ?: (hubCourse?.name ?: "资料"),
                    materials = level?.items ?: emptyList(),
                    isLoading = materialsLoading,
                    onBack = {
                        materialRequestToken++
                        materialsLoading = false
                        if (materialStack.size > 1) {
                            materialStack = materialStack.dropLast(1)
                        } else {
                            materialStack = emptyList()
                            showCourseHub = true
                        }
                    },
                    onOpenItem = { item ->
                        val e = courseEnc
                        val c = hubCourse
                        if (e != null && c != null) {
                            if (item.isFolder) {
                                android.util.Log.i("CxMat", "[folder] ${item.name} id=${item.dataId} type=${item.type}")
                                // 不进 WebView：在当前资料页内下钻一层，返回时回到上一层
                                materialStack = materialStack + MaterialLevel(
                                    title = item.name,
                                    items = emptyList(),
                                    dataId = item.dataId,
                                    dataName = item.name
                                )
                                materialsLoading = true
                                val token = ++materialRequestToken
                                scope.launch {
                                    val list = ChaoxingService.fetchMaterials(
                                        c.courseId, c.clazzId, c.cpi, e,
                                        dataId = item.dataId, dataName = item.name
                                    )
                                    if (token == materialRequestToken && materialsLoading) {
                                        materialStack = materialStack.dropLast(1) + MaterialLevel(
                                            title = item.name,
                                            items = list,
                                            dataId = item.dataId,
                                            dataName = item.name
                                        )
                                    }
                                    materialsLoading = false
                                }
                            } else {
                                // 文件：先进入预览页，URL 在后台解析
                                openWebTitle = item.name
                                openWebUrl = "about:blank"
                                webLoading = true
                                unitInjectJs = null
                                scope.launch {
                                    val preview = ChaoxingService.fetchPreviewUrl(
                                        c.courseId, c.clazzId, c.cpi, item.dataId
                                    ) ?: item.thumbUrl
                                    if (webLoading) {
                                        openWebUrl = preview
                                        webLoading = false
                                    }
                                }
                            }
                        }
                    }
                )
            }
        }

        // 课程功能中间页（讨论 / 资料 / 学习记录）
        ChaoxingPageTransition(
            visible = showCourseHub && hubCourse != null,
            zIndex = 9f
        ) {
            if (hubCourse != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surface)
            ) {
                ChaoxingCourseHubScreen(
                    courseName = hubCourse.name,
                    onBack = { showCourseHub = false },
                    onOpenDiscussion = { /* 待实现 */ },
                    onOpenMaterials = { openMaterialsNative(hubCourse) },
                    onOpenRecords = { /* 待实现 */ }
                )
            }
            }
        }

        // 考试列表页
        val exams = openExams
        var retainedExams by remember { mutableStateOf<List<CxExamItem>?>(null) }
        LaunchedEffect(exams) { if (!exams.isNullOrEmpty()) retainedExams = exams }
        val examsData = exams ?: retainedExams
        AnimatedVisibility(
            visible = exams != null,
            enter = slideInHorizontally(
                animationSpec = AppMotion.enter()
            ) { it },
            exit = slideOutHorizontally(
                animationSpec = AppMotion.exit()
            ) { it },
            modifier = Modifier.zIndex(9f)
        ) {
        if (examsData != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
            ) {
                ChaoxingExamScreen(
                    exams = examsData,
                    isLoading = examsLoading,
                    onBack = {
                        examsRequestToken++
                        examsLoading = false
                        openExams = null
                    },
                    onOpenItem = { item ->
                        if (item.url.isNotBlank()) {
                            openWebTitle = item.name
                            openWebUrl = item.url
                            webLoading = false
                            unitInjectJs = null
                        }
                    }
                )
            }
        }}

        // 课程列表页（从首页「我的课程」进入）
        var retainedCourses by remember { mutableStateOf<List<CxCourseItem>?>(null) }
        LaunchedEffect(showCourseList, courseList) {
            if (showCourseList) retainedCourses = courseList
        }
        val coursesData = if (showCourseList) courseList else retainedCourses
        AnimatedVisibility(
            visible = showCourseList,
            enter = slideInHorizontally(
                animationSpec = AppMotion.enter()
            ) { it },
            exit = slideOutHorizontally(
                animationSpec = AppMotion.exit()
            ) { it },
            modifier = Modifier.zIndex(9f)
        ) {
        if (coursesData != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
            ) {
                ChaoxingCourseListScreen(
                    courses = coursesData,
                    isLoading = false,
                    onBack = { showCourseList = false },
                    onOpenCourse = { c ->
                        showCourseList = false
                        courseEnc = null
                        openCourse = c
                        courseFromList = true
                    }
                )
            }
        }}

        // 作业列表页（全局汇总）
        val works = openWorks
        var retainedWorks by remember {
            mutableStateOf<List<Pair<String, CxWorkItem>>?>(null)
        }
        LaunchedEffect(works) { if (!works.isNullOrEmpty()) retainedWorks = works }
        val worksData = works ?: retainedWorks
        AnimatedVisibility(
            visible = works != null,
            enter = slideInHorizontally(
                animationSpec = AppMotion.enter()
            ) { it },
            exit = slideOutHorizontally(
                animationSpec = AppMotion.exit()
            ) { it },
            modifier = Modifier.zIndex(9f)
        ) {
        if (worksData != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
            ) {
                ChaoxingWorkScreen(
                    title = worksTitle,
                    works = worksData,
                    isLoading = worksLoading,
                    onBack = {
                        worksRequestToken++
                        worksLoading = false
                        openWorks = null
                    },
                    onOpenItem = { _, item ->
                        if (item.url.isNotBlank()) {
                            openWebTitle = item.name
                            openWebUrl = item.url
                            webLoading = false
                            // task-work 的「开始答题」走原生桥，覆盖成直接跳 doHomeWork
                            unitInjectJs = """
                                (function() {
                                  var hijack = function() {
                                    // 优先找页面里的完整 doHomeWork 链接（带 enc）
                                    var m = document.documentElement.innerHTML.match(
                                      /\/work\/phone\/doHomeWork\?[^\s"'<>]{10,500}/
                                    );
                                    if (m) {
                                      window.__cxDoHomeWorkUrl = m[0].replace(/&amp;/g, '&');
                                      return true;
                                    }
                                    return false;
                                  };
                                  hijack();
                                  // 拦截 go()，改为普通跳转
                                  var orig = window.jump;
                                  window.jump = function() {
                                    hijack();
                                    if (window.__cxDoHomeWorkUrl) {
                                      location.href = location.origin + window.__cxDoHomeWorkUrl;
                                      return;
                                    }
                                    if (orig) return orig.apply(this, arguments);
                                  };
                                })();
                            """.trimIndent()
                        }
                    }
                )
            }
        }}

        // 任务点中间页：一节有多个任务点时先选择
        val unit = openUnit
        ChaoxingPageTransition(visible = unit != null, zIndex = 8f) {
            if (unit != null) {
            val (c, detail, knowledge) = unit
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surface)
            ) {
                ChaoxingUnitScreen(
                    course = c,
                    knowledge = knowledge,
                    enc = detail.enc,
                    onBack = { openUnit = null },
                    onOpenJob = { job, total ->
                        // 关掉中间页，否则它的层级高于浏览页会把 WebView 挡住
                        openUnit = null
                        openWebTitle = knowledge.title

                        // 统一路由：按任务点类型分发到不同的内容页
                        val isQuiz = job.title.contains("测验") || job.title.contains("作业")
                        val isVideo = job.title.contains("视频")
                        webLoading = false

                        if (isVideo) {
                            // 视频走知识点的纯净内容页，没有侧栏和章节树
                            openWebUrl = "https://mooc1.chaoxing.com/mooc-ans/knowledge/cards" +
                                "?clazzid=" + c.clazzId +
                                "&courseid=" + c.courseId +
                                "&knowledgeid=" + knowledge.objectId +
                                "&num=" + (job.index - 1).coerceAtLeast(0) +
                                "&ut=s&cpi=" + c.cpi +
                                "&v=2025-0424-1038-3&mooc2=1" +
                                "&isMicroCourse=false&editorPreview=0"
                            unitInjectJs = null
                        } else if (isQuiz) {
                            // 测验在整节页面里，靠 tab 切换显示
                            openWebUrl = "https://mooc1.chaoxing.com/mycourse/studentstudy" +
                                "?chapterId=" + knowledge.objectId +
                                "&courseId=" + c.courseId +
                                "&clazzid=" + c.clazzId +
                                "&cpi=" + c.cpi +
                                "&enc=" + detail.enc +
                                "&mooc2=1"
                            // 切到测验 tab 后，取出 work iframe 的 _src（真实接口地址）再跳过去，
                            // 这样最终展示的是干净的测验页，而不是整站框架
                            unitInjectJs = "changeDisplayContent(" + job.index + "," + total +
                                ",'" + knowledge.objectId + "','" +
                                c.courseId + "','" + c.clazzId + "','');" +
                                "setTimeout(function(){" +
                                "try{var f=document.getElementById('iframe');" +
                                "var i=f.contentDocument.querySelector('iframe[_src]');" +
                                "var s2=i?i.getAttribute('_src'):'';" +
                                "if(s2){window.location.href=s2;}}catch(e){}" +
                                "},2600);"
                        } else {
                            openWebUrl = "https://mooc1.chaoxing.com/mycourse/studentstudy" +
                                "?chapterId=" + knowledge.objectId +
                                "&courseId=" + c.courseId +
                                "&clazzid=" + c.clazzId +
                                "&cpi=" + c.cpi +
                                "&enc=" + detail.enc +
                                "&mooc2=1"
                            unitInjectJs = null
                        }
                    }
                )
            }
            }
        }

        // 原生课程详情页（解析章节树后自绘，桌面 UA 的浏览页再叠加在上层用于学习）
        val currentCourse = openCourse
        ChaoxingPageTransition(visible = currentCourse != null, zIndex = 7f) {
            if (currentCourse != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surface)
            ) {
                ChaoxingCourseScreen(
                    course = currentCourse,
                    worksLoading = worksLoading,
                    onOpenMenus = { showCourseHub = true },
                    onSignedRefresh = {
                        courseEnc = it
                        android.util.Log.i("CxEnc", "[enc] $it")
                    },
                    onOpenWorks = {
                        if (!worksLoading) {
                            worksLoading = true
                            worksTitle = currentCourse.name
                            openWorks = emptyList()
                            val token = ++worksRequestToken
                            scope.launch {
                                val list = runCatching {
                                    ChaoxingService.syncAllWorks(listOf(currentCourse), "")
                                }.getOrDefault(emptyList())
                                if (token == worksRequestToken && openWorks != null) {
                                    openWorks = ChaoxingAppWorkParser.sortForDisplay(list)
                                }
                                worksLoading = false
                            }
                        }
                    },
                    onOpenMaterials = { openMaterialsNative(currentCourse) },
                    onBack = {
                        openCourse = null
                        courseEnc = null
                        if (courseFromList) showCourseList = true
                    },
                    onOpenKnowledge = { c, detail, knowledge ->
                        openUnit = Triple(c, detail, knowledge)
                    }
                )
            }
            }
        }

        // 学习通通用浏览页（课程/作业/资料等官方页面）
        // zIndex 12：必须高于资料页(9f)，这样预览是"盖在上面"，
        // 返回时资料页和文件夹栈都原样保留
        val currentUrl = openWebUrl
        ChaoxingPageTransition(visible = currentUrl != null, zIndex = 12f) {
            if (currentUrl != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surface)
            ) {
                ChaoxingWebScreen(
                    url = currentUrl,
                    title = openWebTitle,
                    onBack = {
                        openWebUrl = null
                        unitInjectJs = null
                        webLoading = false
                    },
                    injectJs = unitInjectJs
                )
                if (webLoading) {
                    AppLoadingState("正在打开…")
                }
            }
            }
        }

        // 学习通登录页（全屏 WebView，层级高于导航栏）
        AnimatedVisibility(
            visible = showChaoxingLogin,
            enter = slideInHorizontally(
                initialOffsetX = { it },
                animationSpec = AppMotion.enter()
            ),
            exit = slideOutHorizontally(
                targetOffsetX = { it },
                animationSpec = AppMotion.exit()
            ),
            modifier = Modifier.zIndex(6f)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surface)
            ) {
                ChaoxingLoginScreen(
                    onLoginSuccess = {
                        isChaoxingLoggedIn = true
                        showChaoxingLogin = false
                    },
                    onBack = {
                        showChaoxingLogin = false
                    }
                )
            }
        }

        // 学习通界面：直接右侧滑入，切 tab 时不会再穿过其它页面
        AnimatedVisibility(
            visible = showChaoxingScreen,
            enter = slideInHorizontally(
                AppMotion.enter()
            ) { if (tabTransitionForward) it else -it },
            exit = slideOutHorizontally(
                AppMotion.enter()
            ) { if (tabTransitionForward) -it else it },
            modifier = Modifier.zIndex(4f)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .offset { IntOffset(tabLayerOffset, 0) }
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.35f))
                        .clickable(
                            indication = null,
                            interactionSource = remember { MutableInteractionSource() }
                        ) {
                            tabTransitionForward = false
                            showChaoxingScreen = false
                            currentTab = 0
                        }
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable(
                                indication = null,
                                interactionSource = remember { MutableInteractionSource() }
                            ) { }
                    ) {
                        AppBackgroundLayer()
                        ChaoxingScreen(
                            isLoggedIn = isChaoxingLoggedIn,
                            onBack = {
                                tabTransitionForward = false
                                showChaoxingScreen = false
                                currentTab = 0
                            },
                            onLogin = {
                                showChaoxingLogin = true
                            },
                            onLogout = {
                                ChaoxingAuth.logout(activity)
                                isChaoxingLoggedIn = false
                            },
                            onOpenCourse = { course ->
                                courseEnc = null
                                openCourse = course
                                courseFromList = false
                            },
                            onScanSign = {
                                showQrScanner = true
                            },
                            onOpenCourseList = { list ->
                                courseList = list
                                showCourseList = true
                            },
                            onOpenExams = {
                                if (openExams == null) {
                                    openExams = emptyList()
                                    examsLoading = true
                                    val token = ++examsRequestToken
                                    scope.launch {
                                        val list = runCatching {
                                            ChaoxingExamParser.sortForDisplay(
                                                ChaoxingService.fetchExams()
                                            )
                                        }.getOrDefault(emptyList())
                                        if (token == examsRequestToken && openExams != null) {
                                            openExams = list
                                        }
                                        examsLoading = false
                                    }
                                }
                            },
                            onOpenAllWorks = { openAllWorksSummary() }
                        )
                    }
                }
            }
        }

        // "我的"界面：直接右侧滑入，切 tab 时不经过学习通
        AnimatedVisibility(
            visible = showMyScreen,
            enter = slideInHorizontally(
                AppMotion.enter()
            ) { if (tabTransitionForward) it else -it },
            exit = slideOutHorizontally(
                AppMotion.enter()
            ) { if (tabTransitionForward) -it else it },
            modifier = Modifier.zIndex(4f)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .offset { IntOffset(tabLayerOffset, 0) }
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.35f))
                        .clickable(
                            indication = null,
                            interactionSource = remember { MutableInteractionSource() }
                        ) {
                            tabTransitionForward = false
                            showMyScreen = false
                            currentTab = 0
                        }
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable(
                                indication = null,
                                interactionSource = remember { MutableInteractionSource() }
                            ) { }
                    ) {
                        AppBackgroundLayer()
                        MyScreen(
                            scheduleViewModel = scheduleViewModel,
                            onNavigateToScheduleManagement = {
                                showScheduleListScreen = true
                            },
                            onNavigateToSettingsHub = {
                                showSettingsHub = true
                            },
                            onNavigateToImport = {
                                showImportScreen = true
                            },
                            onNavigateToUpdateOtherInfo = {
                                showUpdateOtherInfoScreen = true
                            },
                            onNavigateToExamList = {
                                showExamListScreen = true
                            },
                            onNavigateToScore = {
                                showScoreListScreen = true
                            },
                            onNavigateToTrainingPlan = {
                                showTrainingPlanScreen = true
                            },
                            onNavigateToExport = {
                                showExportScreen = true
                                isFromMyScreen = true
                            },
                            onNavigateToAIChat = {
                                showAIChatScreen = true
                            },
                            onNavigateToAIVisionImport = {
                                showAIVisionImportScreen = true
                            },
                            onNavigateToShareCode = {
                                showShareCodeScreen = true
                            },
                            onBack = {
                                tabTransitionForward = false
                                showMyScreen = false
                                currentTab = 0
                            }
                        )
                    }
                }
            }
        }
        
        // 全局唯一的液态玻璃导航：在主 tab 之上、二级页面之下
        val navLensActive = !secondaryOverlayOpen
        HyperOSNavigationBar(
            currentTab = currentTab,
            lensActive = navLensActive,
            onTabSelected = { tab ->
                tabTransitionForward = tab > currentTab
                currentTab = tab
                showChaoxingScreen = tab == 1
                showMyScreen = tab == 2
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .zIndex(4.5f)
                .offset { IntOffset(tabLayerOffset, 0) }
        )
        
        // 添加/编辑课程页面
        AnimatedVisibility(
            visible = showAddEditScreen,
            enter = slideInHorizontally(
                initialOffsetX = { it },
                animationSpec = AppMotion.enter()
            ),
            exit = slideOutHorizontally(
                targetOffsetX = { it },
                animationSpec = AppMotion.exit()
            ),
            modifier = Modifier.zIndex(5f)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Transparent)
            ) {
                AddEditCourseScreen(
                    viewModel = viewModel,
                    courseId = editingCourseId,
                    onNavigateBack = {
                        showAddEditScreen = false
                    },
                    showControls = true,
                    onEditThisWeek = { courseId, courseInstanceId, weekNumber ->
                        editCourseId = courseId
                        editCourseInstanceId = courseInstanceId
                        editCourseWeekNumber = weekNumber
                        showEditCourseScreen = true
                    },
                    settingsManager = settingsManager
                )
            }
        }
        
        // 编辑本周课程
        AnimatedVisibility(
            visible = showEditCourseScreen,
            enter = hyperOSEnterTransition,
            exit = hyperOSExitTransition,
            modifier = Modifier.zIndex(5f)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Transparent)
            ) {
                EditThisWeekCourseScreen(
                    viewModel = viewModel,
                    courseId = editCourseId ?: 0L,
                    courseInstanceId = editCourseInstanceId ?: "",
                    weekNumber = editCourseWeekNumber,
                    onNavigateBack = {
                        showEditCourseScreen = false
                        editCourseId = null
                        editCourseInstanceId = null
                        showAddEditScreen = false
                        editingCourseId = null
                    }
                )
            }
        }
        
        // 导入课表页面
        AnimatedVisibility(
            visible = showImportScreen,
            enter = hyperOSEnterTransition,
            exit = hyperOSExitTransition,
            modifier = Modifier.zIndex(5f)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Transparent)
            ) {
                ImportScreen(
                    viewModel = viewModel,
                    settingsManager = settingsManager,
                    onNavigateBack = {
                        showImportScreen = false
                    },
                    onNavigateToSettings = {
                        showImportScreen = false
                        showSettingsScreen = true
                    }
                )
            }
        }
        
        // 设置中枢页面
        val settingsChildOpen = showAppearanceSettings || showSettingsScreen ||
            showWidgetSettings || showNotificationSettings || showAISettingsScreen ||
            showAnnouncementHistory
        val settingsHubOffset by animateIntAsState(
            targetValue = if (settingsChildOpen) -screenWidthPx else 0,
            animationSpec = AppMotion.enter(),
            label = "settingsHubPush"
        )
        AnimatedVisibility(
            visible = showSettingsHub,
            enter = hyperOSEnterTransition,
            exit = hyperOSExitTransition,
            modifier = Modifier.zIndex(5f)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .offset { IntOffset(settingsHubOffset, 0) }
            ) {
                SettingsHubScreen(
                    onBack = { showSettingsHub = false },
                    onOpenScheduleSettings = { showSettingsScreen = true },
                    onOpenWidgetSettings = {
                        showWidgetSettings = true
                        isFromMyScreen = true
                    },
                    onOpenNotificationSettings = { showNotificationSettings = true },
                    onOpenAiSettings = { showAISettingsScreen = true },
                    onOpenAppearanceSettings = { showAppearanceSettings = true },
                    onOpenUpdateAnnouncements = { showAnnouncementHistory = true }
                )
            }
        }

        // 更新公告历史
        AnimatedVisibility(
            visible = showAnnouncementHistory,
            enter = hyperOSEnterTransition,
            exit = hyperOSExitTransition,
            modifier = Modifier.zIndex(6f)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                UpdateAnnouncementHistoryScreen(
                    onBack = { showAnnouncementHistory = false }
                )
            }
        }

        // 界面设置（主题色 / 底色）
        AnimatedVisibility(
            visible = showAppearanceSettings,
            enter = hyperOSEnterTransition,
            exit = hyperOSExitTransition,
            modifier = Modifier.zIndex(5f)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surface)
            ) {
                AppearanceSettingsScreen(
                    onBack = { showAppearanceSettings = false }
                )
            }
        }

        // 课表设置页面
        AnimatedVisibility(
            visible = showSettingsScreen,
            enter = hyperOSEnterTransition,
            exit = hyperOSExitTransition,
            modifier = Modifier.zIndex(5f)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Transparent)
            ) {
                ScheduleSettingsScreen(
                    settingsManager = settingsManager,
                    scheduleViewModel = scheduleViewModel,
                    onNavigateBack = {
                        showSettingsScreen = false
                    },
                    onSaveComplete = {
                        showSettingsScreen = false
                    }
                )
            }
        }
        
        // 小部件设置页面
        AnimatedVisibility(
            visible = showWidgetSettings,
            enter = hyperOSEnterTransition,
            exit = hyperOSExitTransition,
            modifier = Modifier.zIndex(5f)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Transparent)
            ) {
                WidgetSettingsScreen(
                    onNavigateBack = {
                        showWidgetSettings = false
                    }
                )
            }
        }
        
        // 通知设置屏幕
        AnimatedVisibility(
            visible = showNotificationSettings,
            enter = hyperOSEnterTransition,
            exit = hyperOSExitTransition,
            modifier = Modifier.zIndex(5f)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Transparent)
            ) {
                NotificationSettingsScreen(
                    viewModel = viewModel,
                    scheduleSettingsManager = settingsManager,
                    onNavigateBack = {
                        showNotificationSettings = false
                    }
                )
            }
        }
        
        // 课表列表屏幕
        AnimatedVisibility(
            visible = showScheduleListScreen,
            enter = hyperOSEnterTransition,
            exit = hyperOSExitTransition,
            modifier = Modifier.zIndex(5f)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Transparent)
            ) {
                ScheduleListScreen(
                    scheduleViewModel = scheduleViewModel,
                    onNavigateBack = {
                        showScheduleListScreen = false
                    },
                    onNavigateToSettings = { scheduleId ->
                        showScheduleListScreen = false
                        showSettingsScreen = true
                    }
                )
            }
        }
        
        // 导出屏幕
        AnimatedVisibility(
            visible = showExportScreen,
            enter = hyperOSEnterTransition,
            exit = hyperOSExitTransition,
            modifier = Modifier.zIndex(5f)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Transparent)
            ) {
                ExportScreen(
                    viewModel = viewModel,
                    settingsManager = settingsManager,
                    onNavigateBack = {
                        showExportScreen = false
                    }
                )
            }
        }
        
        // AI设置屏幕
        AnimatedVisibility(
            visible = showAISettingsScreen,
            enter = hyperOSEnterTransition,
            exit = hyperOSExitTransition,
            modifier = Modifier.zIndex(5f)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Transparent)
            ) {
                AISettingsScreen(
                    viewModel = aiChatViewModel,
                    onNavigateBack = {
                        showAISettingsScreen = false
                    },
                    onNavigateToChat = {
                        showAISettingsScreen = false
                        showAIChatScreen = true
                    }
                )
            }
        }
        
        // AI对话屏幕
        AnimatedVisibility(
            visible = showAIChatScreen,
            enter = hyperOSEnterTransition,
            exit = hyperOSExitTransition,
            modifier = Modifier.zIndex(5f)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Transparent)
            ) {
                AIChatScreen(
                    viewModel = aiChatViewModel,
                    onNavigateBack = {
                        showAIChatScreen = false
                    },
                    onNavigateToSettings = {
                        showAIChatScreen = false
                        showAISettingsScreen = true
                    }
                )
            }
        }

        // AI图片识别导入屏幕
        AnimatedVisibility(
            visible = showAIVisionImportScreen,
            enter = hyperOSEnterTransition,
            exit = hyperOSExitTransition,
            modifier = Modifier.zIndex(5f)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Transparent)
            ) {
                AIVisionImportScreen(
                    onNavigateBack = {
                        showAIVisionImportScreen = false
                    },
                    onNavigateToSettings = {
                        showAIVisionImportScreen = false
                        showAISettingsScreen = true
                    }
                )
            }
        }
        
        // 分享课表屏幕
        AnimatedVisibility(
            visible = showShareCodeScreen,
            enter = hyperOSEnterTransition,
            exit = hyperOSExitTransition,
            modifier = Modifier.zIndex(5f)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Transparent)
            ) {
                ShareCodeScreen(
                    onNavigateBack = {
                        showShareCodeScreen = false
                    }
                )
            }
        }
        
        // 考试安排屏幕
        AnimatedVisibility(
            visible = showExamListScreen,
            enter = hyperOSEnterTransition,
            exit = hyperOSExitTransition,
            modifier = Modifier.zIndex(5f)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Transparent)
            ) {
                ExamListScreen(
                    onNavigateBack = {
                        showExamListScreen = false
                    }
                )
            }
        }
        
        // 培养方案屏幕
        AnimatedVisibility(
            visible = showTrainingPlanScreen,
            enter = hyperOSEnterTransition,
            exit = hyperOSExitTransition,
            modifier = Modifier.zIndex(5f)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Transparent)
            ) {
                TrainingPlanScreen(
                    onNavigateBack = {
                        showTrainingPlanScreen = false
                    }
                )
            }
        }

        // 成绩查询屏幕
        AnimatedVisibility(
            visible = showScoreListScreen,
            enter = hyperOSEnterTransition,
            exit = hyperOSExitTransition,
            modifier = Modifier.zIndex(5f)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Transparent)
            ) {
                ScoreListScreen(
                    onNavigateBack = {
                        showScoreListScreen = false
                    }
                )
            }
        }

        // 更新其它信息屏幕
        AnimatedVisibility(
            visible = showUpdateOtherInfoScreen,
            enter = hyperOSEnterTransition,
            exit = hyperOSExitTransition,
            modifier = Modifier.zIndex(5f)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Transparent)
            ) {
                UpdateOtherInfoScreen(
                    scheduleViewModel = scheduleViewModel,
                    onNavigateBack = {
                        showUpdateOtherInfoScreen = false
                    }
                )
            }
        }

        // 课程详情弹窗
        val editScope = rememberCoroutineScope()
        var detailCourseState by remember { mutableStateOf<Course?>(null) }
        
        LaunchedEffect(detailCourseId) {
            detailCourseState = if (detailCourseId != null) {
                viewModel.getCourseById(detailCourseId!!)
            } else {
                null
            }
        }
        
        CourseDetailDialog(
            course = detailCourseState,
            weekNumber = currentWeek,
            isVisible = showCourseDetailDialog,
            onDismiss = { 
                showCourseDetailDialog = false
                detailCourseId = null
                detailCourseState = null
            },
            onEdit = { 
                showCourseDetailDialog = false
                detailCourseId = null
                detailCourseState?.let { course ->
                    editCourseId = course.id
                    editCourseInstanceId = course.courseInstanceId
                    editCourseWeekNumber = course.weekNumber
                    showEditCourseScreen = true
                }
                detailCourseState = null
            },
            onDelete = {
                detailCourseState?.let { course ->
                    editScope.launch {
                        viewModel.deleteCourse(course)
                    }
                }
                showCourseDetailDialog = false
                detailCourseId = null
                detailCourseState = null
            }
        )
    }
    }
    if (showUpdateAnnouncement) {
        UpdateAnnouncementDialog(
            announcement = CurrentUpdateAnnouncement,
            onDismiss = {
                showUpdateAnnouncement = false
                UpdateAnnouncementManager.markShown(context)
            }
        )
    }
}

@Composable
fun HyperOSNavigationBar(
    currentTab: Int,
    onTabSelected: (Int) -> Unit,
    lensActive: Boolean = true,
    modifier: Modifier = Modifier
) {
    val tabs = listOf(
        Triple("课表", Icons.Default.CalendarMonth, 0),
        Triple("学习通", Icons.Default.MenuBook, 1),
        Triple("我的", Icons.Default.Person, 2)
    )
    val accent = MaterialTheme.colorScheme.primary
    val inactive = MaterialTheme.colorScheme.onSurfaceVariant
    var dragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(currentTab.toFloat()) }
    val indicator by animateFloatAsState(
        // 拖动时跟手，松手后永远以当前 tab 为准，避免指示器与页面不同步
        targetValue = if (dragging) dragFraction else currentTab.toFloat(),
        animationSpec = if (dragging) {
            snap()
        } else {
            AppMotion.selectSpring
        },
        label = "liquidIndicator"
    )
    val currentIndicator by rememberUpdatedState(indicator)
    // 手势层不会随 tab 重建，必须用 rememberUpdatedState 读取最新的 tab 与回调
    val currentTabState = rememberUpdatedState(currentTab)
    val onTabSelectedState = rememberUpdatedState(onTabSelected)

    val stretch by animateFloatAsState(
        targetValue = if (dragging) 1.10f else 1f,
        animationSpec = AppMotion.stretchSpring,
        label = "dropletStretch"
    )
    var rowOrigin by remember { mutableStateOf(Offset.Zero) }
    var rowSize by remember { mutableStateOf(IntSize.Zero) }
    val density = LocalDensity.current
    SideEffect {
        if (lensActive && rowSize.width > 0 && rowSize.height > 0) {
            val segment = rowSize.width / 3f
            val gap = with(density) { 5.dp.toPx() }
            val baseWidth = segment - gap
            val width = baseWidth * stretch
            val height = rowSize.height - gap * 2f
            val centerX = (indicator + 0.5f) * segment
            val left = (centerX - width / 2f)
                .coerceIn(gap / 2f, rowSize.width - width - gap / 2f)
            WaterLensState.left = rowOrigin.x + left
            WaterLensState.top = rowOrigin.y + gap
            WaterLensState.width = width
            WaterLensState.height = height
            WaterLensState.strength = with(density) { 6.dp.toPx() }
            WaterLensState.active = true
        } else {
            WaterLensState.active = false
        }
    }
    DisposableEffect(Unit) {
        onDispose { WaterLensState.active = false }
    }
    val shape = RoundedCornerShape(50)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .navigationBarsPadding()
            .padding(top = 6.dp, bottom = 10.dp)
            .height(64.dp)
            .shadow(14.dp, shape, clip = false)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.48f),
                        Color.White.copy(alpha = 0.24f)
                    )
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.55f), shape)
    ) {
        // 可拖动的液滴选中指示器
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    val segment = size.width / 3f
                    val gap = 5.dp.toPx()
                    val baseWidth = segment - gap
                    val width = baseWidth * stretch
                    val height = size.height - gap * 2
                    val centerX = (indicator + 0.5f) * segment
                    val left = (centerX - width / 2f)
                        .coerceIn(gap / 2f, size.width - width - gap / 2f)
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.62f),
                        topLeft = Offset(left, gap),
                        size = Size(width, height),
                        cornerRadius = CornerRadius(height / 2f)
                    )
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.35f),
                        topLeft = Offset(left, gap),
                        size = Size(width, height),
                        cornerRadius = CornerRadius(height / 2f),
                        style = Stroke(width = 1.dp.toPx())
                    )
                }
        )
        val activeIndex = if (dragging) {
            dragFraction.roundToInt().coerceIn(0, 2)
        } else currentTab
        Row(
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned { coords ->
                    rowOrigin = coords.localToRoot(Offset.Zero)
                    rowSize = coords.size
                }
        ) {
            tabs.forEach { (label, icon, index) ->
                val selected = activeIndex == index
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = if (selected) accent else inactive,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.height(3.dp))
                    AppText(
                        text = label,
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (selected) accent else inactive
                    )
                }
            }
        }
        // 顶层透明手势层：固定覆盖整条导航，点击/拖动都用绝对位置判定
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(tabs.size) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val segment = size.width / tabs.size.toFloat()
                        var isDrag = false
                        var lastX = down.position.x
                        drag(down.id) { change ->
                            lastX = change.position.x
                            if (!isDrag &&
                                abs(lastX - down.position.x) > viewConfiguration.touchSlop
                            ) {
                                isDrag = true
                            }
                            if (isDrag) {
                                dragging = true
                                dragFraction =
                                    (lastX / segment - 0.5f).coerceIn(0f, 2f)
                                change.consume()
                            }
                        }
                        val target = (lastX / segment).toInt().coerceIn(0, 2)
                        dragging = false
                        if (target != currentTabState.value) {
                            onTabSelectedState.value(target)
                        }
                    }
                }
        )
    }
}
