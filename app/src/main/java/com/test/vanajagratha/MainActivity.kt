package com.test.vanajagratha

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.graphics.Bitmap
import com.test.vanajagratha.geofence.DangerZone
import com.test.vanajagratha.geofence.GeofenceManager
import android.location.Location
import android.os.Bundle
import android.content.Context
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.firebase.installations.FirebaseInstallations
import com.google.firebase.messaging.FirebaseMessaging
import com.test.vanajagratha.authority.AuthorityActionRecord
import com.test.vanajagratha.authority.AuthorityAuthRepository
import com.test.vanajagratha.authority.ReportActionRepository
import com.test.vanajagratha.data.local.DatabaseProvider
import com.test.vanajagratha.data.local.WildlifeReportEntity
import com.test.vanajagratha.data.repository.WildlifeRepository
import com.test.vanajagratha.profile.CitizenProfile
import com.test.vanajagratha.profile.CitizenProfileRepository
import com.test.vanajagratha.profile.CitizenProfileViewModel
import com.test.vanajagratha.profile.CitizenProfileViewModelFactory
import com.test.vanajagratha.ui.theme.VanajagrathaTheme
import com.test.vanajagratha.worker.SyncReportsWorker
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import android.media.MediaPlayer
import android.speech.tts.TextToSpeech
import androidx.compose.runtime.DisposableEffect
import java.util.UUID
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Card
import androidx.compose.material3.OutlinedButton
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.rememberDrawerState
import androidx.compose.ui.viewinterop.AndroidView
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay

data class ReportUiState(
    val animal: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val statusMessage: String = ""
)

enum class AlertLevel {
    HIGH, NEARBY, NORMAL, UNKNOWN
}

data class AlertUiModel(
    val report: WildlifeReportEntity,
    val distanceMeters: Float?,
    val alertLevel: AlertLevel
)
fun calculateDistanceMeters(
    startLat: Double,
    startLng: Double,
    endLat: Double,
    endLng: Double
): Float {
    val results = FloatArray(1)
    Location.distanceBetween(startLat, startLng, endLat, endLng, results)
    return results[0]
}

fun formatDistance(distanceMeters: Float?): String {
    if (distanceMeters == null) return "Distance unavailable"
    return if (distanceMeters < 1000f) {
        "${distanceMeters.toInt()} m away"
    } else {
        String.format(Locale.getDefault(), "%.1f km away", distanceMeters / 1000f)
    }
}

class MainActivity : ComponentActivity() {

    private var onLocationReadyCallback: ((Double, Double) -> Unit)? = null
    private var onLocationFailedCallback: ((String) -> Unit)? = null

    private lateinit var repository: WildlifeRepository
    private lateinit var citizenProfileViewModel: CitizenProfileViewModel
    private val firestoreRepository = FirestoreRepository()

    private val locationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { permissions ->
            val fineGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true
            val coarseGranted = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true

            if (fineGranted || coarseGranted) {
                fetchCurrentLocation()
            } else {
                onLocationFailedCallback?.invoke("ലൊക്കേഷൻ അനുമതി നിഷേധിച്ചു")
            }
        }
    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            Log.d("FCM", "Notification permission granted: $granted")
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val db = DatabaseProvider.getDatabase(this)
        repository = WildlifeRepository(db.wildlifeDao())

        citizenProfileViewModel = ViewModelProvider(
            this,
            CitizenProfileViewModelFactory(
                CitizenProfileRepository(applicationContext)
            )
        )[CitizenProfileViewModel::class.java]

        val testGeohash = GeoHashHelper.encode(11.6849, 76.1314)
        Log.d("GEOHASH_TEST", "Geohash = $testGeohash")
        FirebaseMessaging.getInstance().subscribeToTopic("wildlife_alerts")
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    Log.d("FCM", "Subscribed to wildlife_alerts")
                } else {
                    Log.e("FCM", "Subscription failed", task.exception)
                }
            }
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        setContent {
            VanajagrathaTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    MainAppContent(
                        repository = repository,
                        citizenProfileViewModel = citizenProfileViewModel,
                        onAnimalSelected = { _, onSuccess, onFailure ->
                            onLocationReadyCallback = onSuccess
                            onLocationFailedCallback = onFailure

                            locationPermissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        },
                        onSubmitReport = { animal, lat, lng, details ->
                            saveReportToLocalAndCloud(
                                animal = animal,
                                latitude = lat,
                                longitude = lng,
                                details = details
                            )
                        }
                    )
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun fetchCurrentLocation() {
        val fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        fusedLocationClient.getCurrentLocation(
            Priority.PRIORITY_HIGH_ACCURACY,
            null
        ).addOnSuccessListener { location ->
            if (location != null) {
                onLocationReadyCallback?.invoke(location.latitude, location.longitude)
            } else {
                onLocationFailedCallback?.invoke("ലൊക്കേഷൻ ലഭിച്ചില്ല. GPS ഓൺ ചെയ്യുക")
            }
        }.addOnFailureListener {
            onLocationFailedCallback?.invoke("ലൊക്കേഷൻ എടുക്കാൻ കഴിഞ്ഞില്ല")
        }
    }

    private fun saveReportToLocalAndCloud(
        animal: String,
        latitude: Double,
        longitude: Double,
        details: String
    ) {
        lifecycleScope.launch {
            try {
                val reportTime = System.currentTimeMillis()

                repository.saveReportLocally(
                    WildlifeReportEntity(
                        animalType = animal,
                        latitude = latitude,
                        longitude = longitude,
                        details = details,
                        photoPath = null,
                        areaType = "UNKNOWN",
                        reportTimeMillis = reportTime,
                        syncStatus = "PENDING"
                    )
                )

                val userId = FirebaseInstallations.getInstance().id.await()

                val fcmToken = try {
                    FirebaseMessaging.getInstance().token.await()
                } catch (e: Exception) {
                    Log.e("FCM_TOKEN", "Token fetch failed", e)
                    ""
                }

                firestoreRepository.saveUserToCloud(
                    userId = userId,
                    fcmToken = fcmToken,
                    latitude = latitude,
                    longitude = longitude
                )

                firestoreRepository.saveReportToCloud(
                    animalType = animal,
                    latitude = latitude,
                    longitude = longitude,
                    details = details,
                    reportTimeMillis = reportTime,
                    createdBy = userId,
                    syncStatus = "PENDING"
                )

                val zone = DangerZone(
                    zoneId = "zone_$reportTime",
                    reportId = "report_$reportTime",
                    animalType = animal,
                    latitude = latitude,
                    longitude = longitude,
                    geohash = GeoHashHelper.encode(latitude, longitude),
                    warningRadiusMeters = 2000f,
                    highRadiusMeters = 500f,
                    createdAtMillis = reportTime,
                    expiresAtMillis = reportTime + (24 * 60 * 60 * 1000L),
                    status = "ACTIVE"
                )

                GeofenceManager(this@MainActivity).addDangerZone(
                    zone = zone,
                    onSuccess = {
                        Log.d("GEOFENCE", "Danger zone added: ${zone.zoneId}")
                    },
                    onFailure = { error ->
                        Log.e("GEOFENCE", "Failed to add danger zone", error)
                    }
                )

                SyncReportsWorker.enqueue(this@MainActivity)

                Toast.makeText(
                    this@MainActivity,
                    "റിപ്പോർട്ട് ലോക്കലായും ക്ലൗഡിലും സേവ് ചെയ്തു",
                    Toast.LENGTH_SHORT
                ).show()
            } catch (e: Exception) {
                Log.e("SAVE_REPORT", "Save failed", e)
                Toast.makeText(
                    this@MainActivity,
                    "സേവ് ചെയ്യാൻ കഴിഞ്ഞില്ല: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    @Composable
    fun MainAppContent(
        repository: WildlifeRepository,
        citizenProfileViewModel: CitizenProfileViewModel,
        onAnimalSelected: (String, (Double, Double) -> Unit, (String) -> Unit) -> Unit,
        onSubmitReport: (String, Double, Double, String) -> Unit
    ) {
        val profile by citizenProfileViewModel.profile.collectAsStateWithLifecycle()

        if (!profile.isRegistered) {
            CitizenRegistrationScreen(
                onSave = { email, mobile ->
                    citizenProfileViewModel.saveProfile(email, mobile)
                }
            )
        } else {
            VanajagrathaRoot(
                repository = repository,
                profile = profile,
                onUpdateEmail = { citizenProfileViewModel.updateEmail(it) },
                onUpdateMobile = { citizenProfileViewModel.updateMobile(it) },
                onDeleteProfile = { citizenProfileViewModel.clearProfile() },
                onAnimalSelected = onAnimalSelected,
                onSubmitReport = onSubmitReport
            )
        }
    }

    enum class VanajagrathaScreen {
        HOME,
        REPORT,
        ALERTS,
        MAP,
        AUTHORITY_LOGIN,
        REPORT_ACTION
    }

    @Composable
    fun VanajagrathaRoot(
        repository: WildlifeRepository,
        profile: CitizenProfile,
        onUpdateEmail: (String) -> Unit,
        onUpdateMobile: (String) -> Unit,
        onDeleteProfile: () -> Unit,
        onAnimalSelected: (String, (Double, Double) -> Unit, (String) -> Unit) -> Unit,
        onSubmitReport: (String, Double, Double, String) -> Unit
    ) {
        var currentScreen by remember { mutableStateOf(VanajagrathaScreen.HOME) }
        var selectedReport by remember { mutableStateOf<WildlifeReportEntity?>(null) }
        var authorizedOfficerEmail by remember { mutableStateOf<String?>(null) }
        var lastEntryScreen by remember { mutableStateOf(VanajagrathaScreen.ALERTS) }

        when (currentScreen) {
            VanajagrathaScreen.HOME -> {
                VanajagrathaHomeScreen(
                    profile = profile,
                    onUpdateEmail = onUpdateEmail,
                    onUpdateMobile = onUpdateMobile,
                    onDeleteProfile = onDeleteProfile,
                    onReportClick = { currentScreen = VanajagrathaScreen.REPORT },
                    onAlertsClick = { currentScreen = VanajagrathaScreen.ALERTS },
                    onMapClick = { currentScreen = VanajagrathaScreen.MAP }
                )
            }

            VanajagrathaScreen.REPORT -> {
                ReportWildlifeScreen(
                    onBackClick = { currentScreen = VanajagrathaScreen.HOME },
                    onAnimalSelected = onAnimalSelected,
                    onSubmitReport = onSubmitReport
                )
            }

            VanajagrathaScreen.ALERTS -> {
                AlertsScreen(
                    repository = repository,
                    onBackClick = { currentScreen = VanajagrathaScreen.HOME },
                    onReportClick = { report: WildlifeReportEntity ->
                        selectedReport = report
                        lastEntryScreen = VanajagrathaScreen.ALERTS
                        currentScreen = VanajagrathaScreen.AUTHORITY_LOGIN
                    }
                )
            }

            VanajagrathaScreen.MAP -> {
                VanyaJeeviMapScreen(
                    repository = repository,
                    onBackClick = { currentScreen = VanajagrathaScreen.HOME },
                    onReportClick = { report: WildlifeReportEntity ->
                        selectedReport = report
                        currentScreen = VanajagrathaScreen.AUTHORITY_LOGIN
                    }
                )
            }

            VanajagrathaScreen.AUTHORITY_LOGIN -> {
                AuthorityLoginScreen(
                    onBackClick = { currentScreen = lastEntryScreen },
                    onLoginSuccess = { email: String ->
                        authorizedOfficerEmail = email
                        currentScreen = VanajagrathaScreen.REPORT_ACTION
                    }
                )
            }

            VanajagrathaScreen.REPORT_ACTION -> {
                val report = selectedReport
                val officer = authorizedOfficerEmail

                if (report != null && officer != null) {
                    ReportActionScreen(
                        report = report,
                        citizenProfile = profile,
                        officerEmail = officer,
                        onBackClick = { currentScreen = lastEntryScreen }
                    )
                } else {
                    currentScreen = lastEntryScreen
                }
            }
        }
    }

    @Composable
    fun HomeFeatureCard(
        modifier: Modifier = Modifier,
        title: String,
        subtitle: String,
        emoji: String,
        containerColor: Color,
        contentColor: Color,
        onClick: () -> Unit
    ) {
        Card(
            modifier = modifier
                .height(168.dp)
                .clickable(onClick = onClick),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = containerColor),
            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = emoji,
                    fontSize = 28.sp
                )

                Column {
                    Text(
                        text = title,
                        color = contentColor,
                        fontSize = 20.sp,
                        lineHeight = 24.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = subtitle,
                        color = contentColor.copy(alpha = 0.8f),
                        fontSize = 13.sp
                    )
                }
            }
        }
    }

    @Composable
    fun CitizenRegistrationScreen(
        onSave: (String, String) -> Unit
    ) {
        var email by remember { mutableStateOf("") }
        var mobile by remember { mutableStateOf("") }

        Surface(
            modifier = Modifier.fillMaxSize()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "വനജാഗ്രത",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "ആപ്പ് ഉപയോഗിക്കാൻ ഇമെയിലും മൊബൈൽ നമ്പറും നൽകുക",
                    fontSize = 16.sp,
                    color = Color.Gray
                )

                Spacer(modifier = Modifier.height(24.dp))

                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Email") },
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = mobile,
                    onValueChange = { mobile = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Mobile Number") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = {
                        if (email.isNotBlank() && mobile.isNotBlank()) {
                            onSave(email, mobile)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF2E7D32),
                        contentColor = Color.White
                    )
                ) {
                    Text(
                        text = "തുടരുക",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    fun VanajagrathaHomeScreen(
        profile: CitizenProfile,
        onUpdateEmail: (String) -> Unit,
        onUpdateMobile: (String) -> Unit,
        onDeleteProfile: () -> Unit,
        onReportClick: () -> Unit,
        onAlertsClick: () -> Unit,
        onMapClick: () -> Unit
    ) {
        var showEmailDialog by remember { mutableStateOf(false) }
        var showMobileDialog by remember { mutableStateOf(false) }
        var showDeleteDialog by remember { mutableStateOf(false) }

        val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
        val scope = rememberCoroutineScope()

        ModalNavigationDrawer(
            drawerState = drawerState,
            drawerContent = {
                ModalDrawerSheet(
                    modifier = Modifier.fillMaxWidth(0.82f)
                ) {
                    HomeDrawerContent(
                        profile = profile,
                        onEditEmail = { showEmailDialog = true },
                        onEditMobile = { showMobileDialog = true },
                        onDeleteProfile = { showDeleteDialog = true }
                    )
                }
            }
        ) {
            Scaffold(
                containerColor = Color(0xFFF6F8F2),
                topBar = {
                    CenterAlignedTopAppBar(
                        title = {
                            Text(
                                text = "വനജാഗ്രത",
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0E5A2A)
                            )
                        },
                        navigationIcon = {
                            IconButton(
                                onClick = {
                                    scope.launch { drawerState.open() }
                                }
                            ) {
                                Text(text = "☰", fontSize = 22.sp, color = Color(0xFF0E5A2A))
                            }
                        },
                        actions = {
                            IconButton(onClick = { }) {
                                Text("🔔", fontSize = 20.sp)
                            }
                        }
                    )
                }
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFFF6F8F2))
                        .padding(innerPadding)
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Card(
                        shape = RoundedCornerShape(26.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF0E5A2A)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp)
                        ) {
                            Text(
                                text = "നിങ്ങളുടെ സമീപത്ത്",
                                color = Color.White.copy(alpha = 0.92f),
                                fontSize = 14.sp
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "2 സജീവ മുന്നറിയിപ്പുകൾ",
                                color = Color.White,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Box(
                                modifier = Modifier
                                    .background(
                                        Color.White.copy(alpha = 0.18f),
                                        RoundedCornerShape(14.dp)
                                    )
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = "വിശദാംശങ്ങൾ കാണുക",
                                    color = Color.White,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Text(
                        text = "സുരക്ഷാ സേവനങ്ങൾ",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF17351F)
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        HomeFeatureCard(
                            modifier = Modifier.weight(1f),
                            title = "മൃഗത്തെ\nറിപ്പോർട്ട് ചെയ്യുക",
                            subtitle = "എളുപ്പത്തിൽ റിപ്പോർട്ട് നൽകാം",
                            emoji = "🐾",
                            containerColor = Color(0xFF0E5A2A),
                            contentColor = Color.White,
                            onClick = onReportClick
                        )

                        HomeFeatureCard(
                            modifier = Modifier.weight(1f),
                            title = "സമീപത്തെ\nമുന്നറിയിപ്പുകൾ",
                            subtitle = "അലേർട്ടുകൾ കാണുക",
                            emoji = "🔔",
                            containerColor = Color.White,
                            contentColor = Color(0xFF17351F),
                            onClick = onAlertsClick
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        HomeFeatureCard(
                            modifier = Modifier.weight(1f),
                            title = "വനജീവി മാപ്പ്",
                            subtitle = "മാപ്പിൽ കാണുക",
                            emoji = "🗺️",
                            containerColor = Color.White,
                            contentColor = Color(0xFF17351F),
                            onClick = onMapClick
                        )

                        HomeFeatureCard(
                            modifier = Modifier.weight(1f),
                            title = "അടിയന്തര\nനമ്പറുകൾ",
                            subtitle = "സഹായത്തിനായി വിളിക്കുക",
                            emoji = "📞",
                            containerColor = Color.White,
                            contentColor = Color(0xFF17351F),
                            onClick = { }
                        )
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFFDFDF9)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "പ്രകൃതിയെ സംരക്ഷിക്കാം, ജീവൻ രക്ഷിക്കാം",
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                            color = Color(0xFF6A7D6E),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))
                }
            }

            if (showEmailDialog) {
                EditValueDialog(
                    title = "Change Email",
                    initialValue = profile.email,
                    label = "Email",
                    onDismiss = { showEmailDialog = false },
                    onSave = { newEmail: String ->
                        onUpdateEmail(newEmail)
                        showEmailDialog = false
                    }
                )
            }

            if (showMobileDialog) {
                EditValueDialog(
                    title = "Change Mobile",
                    initialValue = profile.mobile,
                    label = "Mobile Number",
                    onDismiss = { showMobileDialog = false },
                    onSave = { newMobile: String ->
                        onUpdateMobile(newMobile)
                        showMobileDialog = false
                    }
                )
            }

            if (showDeleteDialog) {
                AlertDialog(
                    onDismissRequest = { showDeleteDialog = false },
                    title = { Text("Delete Data") },
                    text = { Text("Stored email and mobile will be removed from this app.") },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                onDeleteProfile()
                                showDeleteDialog = false
                            }
                        ) {
                            Text("Delete", color = Color.Red)
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showDeleteDialog = false }) {
                            Text("Cancel")
                        }
                    }
                )
            }
        }
    }

    @Composable
    fun HomeDrawerContent(
        profile: CitizenProfile,
        onEditEmail: () -> Unit,
        onEditMobile: () -> Unit,
        onDeleteProfile: () -> Unit
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .background(Color(0xFFF7F8F3))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF1B5E20))
                    .padding(20.dp)
            ) {
                Column {
                    Text(
                        text = "👤",
                        fontSize = 40.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Citizen Profile",
                        color = Color.White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = profile.email,
                        color = Color.White,
                        fontSize = 14.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = profile.mobile,
                        color = Color.White,
                        fontSize = 14.sp
                    )
                }
            }

            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DrawerMenuItem(text = "Change Email", onClick = onEditEmail)
                DrawerMenuItem(text = "Change Mobile", onClick = onEditMobile)
                DrawerMenuItem(
                    text = "Delete Data",
                    textColor = Color.Red,
                    onClick = onDeleteProfile
                )
            }
        }
    }

    @Composable
    fun DrawerMenuItem(
        text: String,
        textColor: Color = Color(0xFF17351F),
        onClick: () -> Unit
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Text(
                text = text,
                modifier = Modifier.padding(16.dp),
                color = textColor,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }


    @Composable
    fun SmallActionChip(
        text: String,
        onClick: () -> Unit
    ) {
        Box(
            modifier = Modifier
                .background(Color.White, RoundedCornerShape(14.dp))
                .clickable(onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Text(
                text = text,
                color = Color(0xFF0E5A2A),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    fun AuthorityLoginScreen(
        onBackClick: () -> Unit,
        onLoginSuccess: (String) -> Unit
    ) {
        val authRepository = remember { AuthorityAuthRepository() }
        val coroutineScope = rememberCoroutineScope()

        var email by remember { mutableStateOf("") }
        var password by remember { mutableStateOf("") }
        var errorText by remember { mutableStateOf<String?>(null) }
        var loading by remember { mutableStateOf(false) }

        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = { Text("Authority Login", fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = onBackClick) {
                            Text("←", fontSize = 22.sp)
                        }
                    }
                )
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(20.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "Authorized officials only",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(20.dp))

                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Official Email") },
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Password") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation()
                )

                if (errorText != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = errorText ?: "",
                        color = Color.Red,
                        fontSize = 14.sp
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = {
                        if (email.isBlank() || password.isBlank()) {
                            errorText = "Enter email and password"
                            return@Button
                        }

                        loading = true
                        errorText = null

                        coroutineScope.launch {
                            val result = authRepository.signIn(email, password)
                            loading = false

                            result.onSuccess { loggedInEmail: String ->
                                onLoginSuccess(loggedInEmail)
                            }.onFailure { throwable: Throwable ->
                                errorText = throwable.message ?: "Login failed"
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF1565C0),
                        contentColor = Color.White
                    )
                ) {
                    Text(
                        text = if (loading) "Signing in..." else "Login",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    @Composable
    fun EditValueDialog(
        title: String,
        initialValue: String,
        label: String,
        onDismiss: () -> Unit,
        onSave: (String) -> Unit
    ) {
        var value by remember(initialValue) { mutableStateOf(initialValue) }

        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(title) },
            text = {
                OutlinedTextField(
                    value = value,
                    onValueChange = { value = it },
                    label = { Text(label) },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (value.isNotBlank()) {
                            onSave(value)
                        }
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
            }
        )
    }

    @Composable
    fun HomeActionButton(
        text: String,
        onClick: () -> Unit
    ) {
        Button(
            onClick = onClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(72.dp),
            shape = RoundedCornerShape(16.dp),
            contentPadding = PaddingValues(vertical = 12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFF2E7D32),
                contentColor = Color.White
            )
        ) {
            Text(
                text = text,
                fontSize = 20.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    fun ReportWildlifeScreen(
        onBackClick: () -> Unit,
        onAnimalSelected: (String, (Double, Double) -> Unit, (String) -> Unit) -> Unit,
        onSubmitReport: (String, Double, Double, String) -> Unit
    ) {
        var reportUiState by remember { mutableStateOf(ReportUiState()) }
        var extraDetails by remember { mutableStateOf("") }
        var capturedPhoto by remember { mutableStateOf<Bitmap?>(null) }

        val context = LocalContext.current

        val cameraLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.TakePicturePreview()
        ) { bitmap ->
            if (bitmap != null) {
                capturedPhoto = bitmap
                Toast.makeText(context, "ഫോട്ടോ ചേർത്തു", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "ഫോട്ടോ ലഭിച്ചില്ല", Toast.LENGTH_SHORT).show()
            }
        }

        val animalClickHandler: (String) -> Unit = { animal ->
            onAnimalSelected(
                animal,
                { lat, lng ->
                    reportUiState = ReportUiState(
                        animal = animal,
                        latitude = lat,
                        longitude = lng,
                        statusMessage = "സമീപ പ്രദേശത്ത് അടുത്തിടെ വന്യജീവി സാന്നിധ്യം റിപ്പോർട്ട് ചെയ്തു"
                    )
                },
                { errorMessage ->
                    Toast.makeText(context, errorMessage, Toast.LENGTH_SHORT).show()
                }
            )
        }

        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Text(
                            text = "മൃഗ റിപ്പോർട്ട്",
                            fontWeight = FontWeight.Bold
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onBackClick) {
                            Text(text = "←", fontSize = 22.sp)
                        }
                    }
                )
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.Top
            ) {
                Text(
                    text = "മൃഗം തിരഞ്ഞെടുക്കുക",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(20.dp))

                AnimalRow(
                    leftText = "🐘 ആന",
                    rightText = "🐗 കാട്ടുപന്നി",
                    onAnimalSelected = animalClickHandler
                )

                Spacer(modifier = Modifier.height(12.dp))

                AnimalRow(
                    leftText = "🐃 ഗൗർ",
                    rightText = "🐆 പുലി",
                    onAnimalSelected = animalClickHandler
                )

                Spacer(modifier = Modifier.height(12.dp))

                AnimalRow(
                    leftText = "🐅 കടുവ",
                    rightText = "🐻 കരടി",
                    onAnimalSelected = animalClickHandler
                )

                Spacer(modifier = Modifier.height(12.dp))

                AnimalRow(
                    leftText = "🐍 പാമ്പ്",
                    rightText = "📌 മറ്റ്",
                    onAnimalSelected = animalClickHandler
                )

                if (reportUiState.animal.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(24.dp))

                    ReportPreviewCard(
                        reportUiState = reportUiState,
                        extraDetails = extraDetails,
                        onExtraDetailsChange = { newValue: String ->
                            extraDetails = newValue
                        },
                        capturedPhoto = capturedPhoto,
                        onCameraClick = {
                            cameraLauncher.launch(null)
                        },
                        onSubmitClick = {
                            val lat = reportUiState.latitude
                            val lng = reportUiState.longitude

                            if (lat != null && lng != null) {
                                onSubmitReport(
                                    reportUiState.animal,
                                    lat,
                                    lng,
                                    extraDetails
                                )
                            } else {
                                Toast.makeText(
                                    context,
                                    "ലൊക്കേഷൻ ലഭ്യമല്ല",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    )
                }
            }
        }
    }

    @Composable
    fun AnimalRow(
        leftText: String,
        rightText: String,
        onAnimalSelected: (String) -> Unit
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = { onAnimalSelected(leftText.substringAfter(" ")) },
                modifier = Modifier.weight(1f)
            ) {
                Text(text = leftText)
            }

            OutlinedButton(
                onClick = { onAnimalSelected(rightText.substringAfter(" ")) },
                modifier = Modifier.weight(1f)
            ) {
                Text(text = rightText)
            }
        }
    }

    @Composable
    fun ReportPreviewCard(
        reportUiState: ReportUiState,
        extraDetails: String,
        onExtraDetailsChange: (String) -> Unit,
        capturedPhoto: Bitmap?,
        onCameraClick: () -> Unit,
        onSubmitClick: () -> Unit
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFF7F8F3))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "തിരഞ്ഞെടുത്ത മൃഗം: ${reportUiState.animal}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = reportUiState.statusMessage,
                    color = Color(0xFF33691E),
                    fontSize = 14.sp
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = extraDetails,
                    onValueChange = onExtraDetailsChange,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("കൂടുതൽ വിവരങ്ങൾ") }
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedButton(
                    onClick = onCameraClick,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("ഫോട്ടോ എടുക്കുക")
                }

                if (capturedPhoto != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Image(
                        bitmap = capturedPhoto.asImageBitmap(),
                        contentDescription = "Captured photo",
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = onSubmitClick,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF2E7D32),
                        contentColor = Color.White
                    )
                ) {
                    Text("റിപ്പോർട്ട് സമർപ്പിക്കുക")
                }
            }
        }
    }


    @Composable
    fun AlertItem(
        item: AlertUiModel,
        onClick: () -> Unit
    ) {
        val report = item.report
        val timeText = remember(report.reportTimeMillis) {
            formatReportTime(report.reportTimeMillis)
        }

        val reportId = remember(report) {
            "${report.reportTimeMillis}_${report.latitude}_${report.longitude}"
        }

        val backgroundColor = when (item.alertLevel) {
            AlertLevel.HIGH -> Color(0xFFFFEBEE)
            AlertLevel.NEARBY -> Color(0xFFFFF8E1)
            AlertLevel.NORMAL -> Color(0xFFE8F5E9)
            AlertLevel.UNKNOWN -> Color(0xFFF5F5F5)
        }

        val titleColor = when (item.alertLevel) {
            AlertLevel.HIGH -> Color(0xFFC62828)
            AlertLevel.NEARBY -> Color(0xFFEF6C00)
            AlertLevel.NORMAL -> Color(0xFF2E7D32)
            AlertLevel.UNKNOWN -> Color(0xFF616161)
        }

        val alertLabel = when (item.alertLevel) {
            AlertLevel.HIGH -> "HIGH ALERT - within 500 m"
            AlertLevel.NEARBY -> "NEARBY ALERT - within 2 km"
            AlertLevel.NORMAL -> "General alert"
            AlertLevel.UNKNOWN -> "Distance unavailable"
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onClick() }
                .background(
                    color = backgroundColor,
                    shape = RoundedCornerShape(14.dp)
                )
                .padding(14.dp)
        ) {
            Text(
                text = alertLabel,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = titleColor
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = report.animalType,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = titleColor
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "Location: ${report.latitude}, ${report.longitude}",
                fontSize = 14.sp
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = formatDistance(item.distanceMeters),
                fontSize = 14.sp,
                color = Color(0xFF1B5E20),
                fontWeight = FontWeight.Medium
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "Report ID: $reportId",
                fontSize = 12.sp,
                color = Color(0xFF616161)
            )

            if (report.details.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = report.details,
                    fontSize = 14.sp
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "Sync status: ${report.syncStatus}",
                fontSize = 12.sp,
                color = Color(0xFF1565C0)
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = timeText,
                fontSize = 12.sp,
                color = Color.Gray
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Tap to open authority action",
                fontSize = 13.sp,
                color = Color(0xFF0D47A1),
                fontWeight = FontWeight.Medium
            )
        }
    }

    fun formatReportTime(reportTimeMillis: Long): String {
        val format = SimpleDateFormat("HH:mm, dd-MM-yyyy", Locale.getDefault())
        return format.format(Date(reportTimeMillis))
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    fun ReportActionScreen(
        report: WildlifeReportEntity,
        citizenProfile: CitizenProfile,
        officerEmail: String,
        onBackClick: () -> Unit
    ) {
        val repository = remember { ReportActionRepository() }
        val coroutineScope = rememberCoroutineScope()

        var assignedTo by remember { mutableStateOf("") }
        var responseLocationLabel by remember { mutableStateOf("") }
        var taskStatus by remember { mutableStateOf("PENDING") }
        var actionDescription by remember { mutableStateOf("") }
        var completed by remember { mutableStateOf(false) }
        var saveMessage by remember { mutableStateOf<String?>(null) }

        val reportId = remember(report) {
            "${report.reportTimeMillis}_${report.latitude}_${report.longitude}"
        }

        LaunchedEffect(reportId) {
            val existing = repository.getAction(reportId)
            if (existing != null) {
                assignedTo = existing.assignedTo
                responseLocationLabel = existing.responseLocationLabel
                taskStatus = existing.taskStatus
                actionDescription = existing.actionDescription
                completed = existing.completed
            }
        }

        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = { Text("Report Action", fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = onBackClick) {
                            Text("←", fontSize = 22.sp)
                        }
                    }
                )
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "Reporter Details",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(12.dp))
                Text("Email: ${citizenProfile.email}", fontSize = 15.sp)
                Spacer(modifier = Modifier.height(4.dp))
                Text("Mobile: ${citizenProfile.mobile}", fontSize = 15.sp)

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text = "Sighting Details",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(12.dp))
                Text("Report ID: $reportId", fontSize = 14.sp, color = Color(0xFF616161))
                Spacer(modifier = Modifier.height(4.dp))
                Text("Animal: ${report.animalType}", fontSize = 15.sp)
                Spacer(modifier = Modifier.height(4.dp))
                Text("Latitude: ${report.latitude}", fontSize = 15.sp)
                Spacer(modifier = Modifier.height(4.dp))
                Text("Longitude: ${report.longitude}", fontSize = 15.sp)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Details: ${report.details.ifBlank { "No extra details" }}",
                    fontSize = 15.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Sync status: ${report.syncStatus}",
                    fontSize = 15.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Report Time: ${formatReportTime(report.reportTimeMillis)}",
                    fontSize = 15.sp
                )

                Spacer(modifier = Modifier.height(20.dp))

                OutlinedTextField(
                    value = assignedTo,
                    onValueChange = { assignedTo = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Assign Task To") },
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = responseLocationLabel,
                    onValueChange = { responseLocationLabel = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Location Update") },
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = taskStatus,
                    onValueChange = { taskStatus = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Task Status") },
                    placeholder = { Text("PENDING / IN_PROGRESS / DONE") },
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = actionDescription,
                    onValueChange = { actionDescription = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp),
                    label = { Text("Description / Action Notes") },
                    maxLines = 6
                )

                Spacer(modifier = Modifier.height(12.dp))

                Row {
                    Checkbox(
                        checked = completed,
                        onCheckedChange = { completed = it }
                    )
                    Text(
                        text = "Mark task as done",
                        modifier = Modifier.padding(top = 12.dp)
                    )
                }

                if (saveMessage != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = saveMessage ?: "",
                        color = Color(0xFF1B5E20),
                        fontSize = 14.sp
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = {
                        coroutineScope.launch {
                            val now = System.currentTimeMillis()

                            val existing = repository.getAction(reportId)
                            val createdAt = existing?.createdAt ?: now

                            val record = AuthorityActionRecord(
                                reportId = reportId,
                                reporterEmail = citizenProfile.email,
                                reporterMobile = citizenProfile.mobile,
                                animalType = report.animalType,
                                sightingLatitude = report.latitude,
                                sightingLongitude = report.longitude,
                                sightingDetails = report.details,
                                assignedTo = assignedTo,
                                assignedBy = officerEmail,
                                responseLocationLabel = responseLocationLabel,
                                taskStatus = taskStatus,
                                actionDescription = actionDescription,
                                completed = completed,
                                updatedAt = now,
                                createdAt = createdAt
                            )

                            val result = repository.saveOrUpdateAction(record)
                            saveMessage = if (result.isSuccess) {
                                "Action saved successfully"
                            } else {
                                "Failed to save action"
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF2E7D32),
                        contentColor = Color.White
                    )
                ) {
                    Text(
                        text = "Save Action Record",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    fun VanyaJeeviMapScreen(
        repository: WildlifeRepository,
        onBackClick: () -> Unit,
        onReportClick: (WildlifeReportEntity) -> Unit
    ) {
        val context = LocalContext.current

        val reports by repository.observeAllReports()
            .collectAsStateWithLifecycle(initialValue = emptyList())

        DisposableEffect(context) {
            org.osmdroid.config.Configuration.getInstance().load(
                context,
                context.getSharedPreferences("osmdroid", Context.MODE_PRIVATE)
            )
            org.osmdroid.config.Configuration.getInstance().userAgentValue = context.packageName

            onDispose { }
        }

        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = { Text("Vanya Jeevi Map", fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = onBackClick) {
                            Text("←", fontSize = 22.sp)
                        }
                    }
                )
            }
        ) { innerPadding ->
            if (reports.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(20.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "No wildlife reports available",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Submit a wildlife report first to see markers on the map.",
                        fontSize = 14.sp,
                        color = Color.Gray
                    )
                }
            } else {
                AndroidView(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    factory = { ctx ->
                        MapView(ctx).apply {
                            setTileSource(TileSourceFactory.MAPNIK)
                            setMultiTouchControls(true)
                            controller.setZoom(12.0)
                            controller.setCenter(GeoPoint(11.6854, 76.1310))
                        }
                    },
                    update = { mapView ->
                        mapView.overlays.clear()

                        val myLocationOverlay = MyLocationNewOverlay(
                            GpsMyLocationProvider(context),
                            mapView
                        ).apply {
                            enableMyLocation()
                        }
                        mapView.overlays.add(myLocationOverlay)

                        reports.forEach { report ->
                            val marker = Marker(mapView).apply {
                                position = GeoPoint(report.latitude, report.longitude)
                                title = report.animalType
                                subDescription = if (report.details.isNotBlank()) {
                                    report.details
                                } else {
                                    "Wildlife sighting"
                                }
                                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)

                                setOnMarkerClickListener { _, _ ->
                                    onReportClick(report)
                                    true
                                }
                            }
                            mapView.overlays.add(marker)
                        }

                        val latestReport = reports.lastOrNull()
                        if (latestReport != null) {
                            mapView.controller.setCenter(
                                GeoPoint(latestReport.latitude, latestReport.longitude)
                            )
                        }

                        mapView.invalidate()
                    }
                )
            }
        }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    fun AlertsScreen(
        repository: WildlifeRepository,
        onBackClick: () -> Unit,
        onReportClick: (WildlifeReportEntity) -> Unit
    ) {
        val context = LocalContext.current

        val reports by repository.observeAllReports()
            .collectAsStateWithLifecycle(initialValue = emptyList())

        var currentLocation by remember { mutableStateOf<Location?>(null) }
        var ttsReady by remember { mutableStateOf(false) }
        val textToSpeechState = remember { mutableStateOf<TextToSpeech?>(null) }

        val sirenPlayer: MediaPlayer? = remember {
            try {
                MediaPlayer.create(context, R.raw.alert_high)
            } catch (_: Exception) {
                null
            }
        }

        LaunchedEffect(Unit) {
            try {
                val fusedLocationClient = LocationServices.getFusedLocationProviderClient(context)
                currentLocation = fusedLocationClient
                    .getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
                    .await()
            } catch (_: Exception) {
                currentLocation = null
            }
        }

        DisposableEffect(context) {
            val initListener = TextToSpeech.OnInitListener { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val result = textToSpeechState.value?.setLanguage(Locale("ml", "IN"))
                    ttsReady = result != TextToSpeech.LANG_MISSING_DATA &&
                            result != TextToSpeech.LANG_NOT_SUPPORTED
                } else {
                    ttsReady = false
                }
            }

            textToSpeechState.value = TextToSpeech(context, initListener)

            onDispose {
                textToSpeechState.value?.stop()
                textToSpeechState.value?.shutdown()
                textToSpeechState.value = null
                sirenPlayer?.release()
            }
        }

        fun animalNameMalayalam(animal: String): String {
            return when (animal.trim().lowercase(Locale.getDefault())) {
                "elephant" -> "ആന"
                "leopard" -> "പുലി"
                "tiger" -> "കടുവ"
                "wild boar" -> "കാട്ടുപന്നി"
                "boar" -> "കാട്ടുപന്നി"
                "bison" -> "കാട്ടുപോത്ത്"
                "bear" -> "കരടി"
                "monkey" -> "കുരങ്ങ്"
                else -> animal
            }
        }

        val alertItems = reports.map { report ->
            val distance = currentLocation?.let { location ->
                calculateDistanceMeters(
                    startLat = location.latitude,
                    startLng = location.longitude,
                    endLat = report.latitude,
                    endLng = report.longitude
                )
            }

            val level = when {
                distance == null -> AlertLevel.UNKNOWN
                distance <= 500f -> AlertLevel.HIGH
                distance <= 2000f -> AlertLevel.NEARBY
                else -> AlertLevel.NORMAL
            }

            AlertUiModel(
                report = report,
                distanceMeters = distance,
                alertLevel = level
            )
        }.sortedBy { it.distanceMeters ?: Float.MAX_VALUE }

        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = { Text("Nearby Alerts", fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = onBackClick) {
                            Text("←", fontSize = 22.sp)
                        }
                    }
                )
            }
        ) { innerPadding ->
            if (reports.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(20.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "No alerts available",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Submit a wildlife report first.",
                        fontSize = 14.sp,
                        color = Color.Gray
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    itemsIndexed(alertItems) { _, item ->
                        AlertItem(
                            item = item,
                            onClick = {
                                try {
                                    sirenPlayer?.seekTo(0)
                                    sirenPlayer?.start()
                                } catch (_: Exception) {
                                }

                                val animalName = animalNameMalayalam(item.report.animalType)
                                val spokenText = "$animalName കണ്ടതായി റിപ്പോർട്ട് ലഭിച്ചു"

                                if (ttsReady) {
                                    try {
                                        textToSpeechState.value?.stop()
                                        textToSpeechState.value?.speak(
                                            spokenText,
                                            TextToSpeech.QUEUE_FLUSH,
                                            null,
                                            UUID.randomUUID().toString()
                                        )
                                    } catch (_: Exception) {
                                    }
                                }

                                onReportClick(item.report)
                            }
                        )
                    }
                }
            }
        }
    }
}