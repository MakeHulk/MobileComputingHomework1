package com.example.composetutorial

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.contract.ActivityResultContracts.*
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.draw.clip
import com.example.composetutorial.ui.theme.ComposeTutorialTheme
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import kotlinx.serialization.Serializable
import androidx.navigation.NavHostController
import coil3.compose.rememberAsyncImagePainter
import java.io.File
import java.io.FileOutputStream

private const val CHANNEL_ID = "notification_channel"

class MainActivity : ComponentActivity() {
    private lateinit var gyroscope: MeasurableSensor
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        gyroscope = Gyroscope(applicationContext)
        createNotificationChannel(context = this)
        gyroscope.startListening()
        gyroscope.setOnSensorValuesChangedListener { values ->
            val x = values[0]
            val y = values[1]
            val z = values[2]
            run { if (x > 1 || y > 1 || z > 1){
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    showSimpleNotificationOpenActivity(applicationContext, "Click here to open the conversation")
                }
            }
            }
        }
        enableEdgeToEdge()
        setContent {
            ComposeTutorialTheme {
                val applicationContext = applicationContext
                MyAppNavHost(applicationContext)
            }
        }
    }
}

data class Message(val author: String, val body: String)

@Composable
fun MessageCard(applicationContext: Context, msg : Message, profilePictureUri: Uri, onNavigateToProfile: () -> Unit) {
    var author: String by remember {
        mutableStateOf(loadAuthorName(applicationContext))
    }
    Row(modifier = Modifier.padding(all = 8.dp)) {
        Image(
            painter = rememberAsyncImagePainter(profilePictureUri),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .border(1.5.dp, MaterialTheme.colorScheme.primary, CircleShape)
                .clickable(onClick = onNavigateToProfile)
        )

        Spacer(modifier = Modifier.width(8.dp))

        var isExpanded by remember { mutableStateOf(false) }
        val surfaceColor by animateColorAsState(
            if (isExpanded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
        )

        Column(modifier = Modifier.clickable { isExpanded = !isExpanded}) {
            Text(
                text = author,
                color = MaterialTheme.colorScheme.secondary,
                style = MaterialTheme.typography.titleSmall
            )

            Spacer(modifier = Modifier.height(4.dp))

            Surface(
                shape = MaterialTheme.shapes.medium,
                shadowElevation = 1.dp,
                color = surfaceColor,
                modifier = Modifier
                    .animateContentSize()
                    .padding(1.dp)
            ) {
                Text(
                    text = msg.body,
                    modifier = Modifier.padding(all = 4.dp),
                    maxLines = if (isExpanded) Int.MAX_VALUE else 1,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

        }
    }
}

@Serializable
object Conversation

@Serializable
object Profile

@Composable
fun NotificationButton() {
    val context = LocalContext.current
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            showSimpleNotificationOpenActivity(context, "You have allowed notifications for this app.\n You sure that's a good idea?")
        } else {
            // no permission
        }
    }
    Button(onClick = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val hasPermission = ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (hasPermission) {
                showSimpleNotificationOpenActivity(context, "Stop clicking me, you already have notifications enabled!")
            } else {
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }) {
        Text("Enable notifications")
    }
}

fun showSimpleNotificationOpenActivity(context: Context, content: String) {
    val intent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
    }
    val pendingIntent = PendingIntent.getActivity(
        context,
        0,
        intent,
        PendingIntent.FLAG_IMMUTABLE
    )
    val builder = NotificationCompat.Builder(context, CHANNEL_ID)
        .setSmallIcon(android.R.drawable.ic_dialog_info)
        .setContentTitle("Epic Example App")
        .setContentText(content)
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setContentIntent(pendingIntent)
        .setAutoCancel(true)
    if (ActivityCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
        NotificationManagerCompat.from(context).notify(101, builder.build())
    }
}
@Composable
fun MyAppNavHost(
    applicationContext: Context,
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
) {
    var profilePictureUri: Uri by remember { mutableStateOf(loadProfilePicture(applicationContext))}
    NavHost(
        modifier = modifier,
        navController = navController,
        startDestination = Conversation
    ) {
        composable<Conversation> {
            Conversation(
                messages=SampleData.conversationSample,
                onNavigateToProfile = {
                    navController.navigate(Profile)
                },
                applicationContext,
                profilePictureUri
            )
        }
        composable<Profile> {
            ProfileScreen(
                applicationContext,
                onNavigateToConversation = {
                    navController.navigate(route = Conversation)
                    { popUpTo(Conversation) { inclusive = true } }
                },
                profilePictureUri
            ) { changedProfilePicture ->
                profilePictureUri = changedProfilePicture
            }
        }
    }
}

@Composable
fun ProfileScreen(
    applicationContext: Context,
    onNavigateToConversation: () -> Unit,
    profilePictureUri: Uri,
    onChangedProfilePicture: (Uri) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)

    ){
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
        ){

            NotificationButton()

            Spacer(modifier = Modifier.height(32.dp))

            ImagePicker(
                applicationContext,
                profilePictureUri
            ) { changedProfilePicture ->
                onChangedProfilePicture(changedProfilePicture)
            }

            Spacer(modifier = Modifier.height(32.dp))

            InputTextField(applicationContext)
        }



        Button(onClick = onNavigateToConversation,
            modifier = Modifier
                .padding(30.dp)
                .align(alignment = Alignment.BottomCenter)
        ) {
            Text(
                text = "Go back to conversation"
            )
        }

    }
}

fun createNotificationChannel(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val name = "Homework 4 notification"
        val descriptionText = "This channel is used for general alerts"
        val importance = NotificationManager.IMPORTANCE_DEFAULT
        val channel = NotificationChannel(CHANNEL_ID, name, importance).apply {
            description = descriptionText
        }
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.createNotificationChannel(channel)
    }

}

fun saveProfilePicture(applicationContext: Context, profilePictureUri: Uri) {
    val filename = "profile_picture"
    val file = File(applicationContext.filesDir, filename)
    val resolver = applicationContext.contentResolver
    resolver.openInputStream(profilePictureUri).use { inputStream ->
        FileOutputStream(file).use { outputStream ->
            inputStream?.copyTo(outputStream)
        }
    }
}

fun saveName(applicationContext: Context, newName: String) {
    val filename = "author"
    applicationContext.openFileOutput(filename, Context.MODE_PRIVATE).use {
        it.write(newName.toByteArray())
    }
}

fun loadAuthorName(applicationContext: Context): String {
    val filename = "author"
    return try {
        applicationContext.openFileInput(filename).bufferedReader().use { it.readText().replace("\n", "") }
    } catch (_: Exception){
        "author"
    }
}

fun loadProfilePicture(applicationContext: Context): Uri {
    val filename = "profile_picture"
    return try {
        val file = File(applicationContext.filesDir, filename)
        Uri.fromFile(file)
    } catch (_: Exception){
        Uri.EMPTY
    }
}

@Composable
fun InputTextField(applicationContext: Context) {

    var author: String by remember {
        mutableStateOf(loadAuthorName(applicationContext))
    }
    OutlinedTextField(
        value = author,
        onValueChange = { newAuthor ->
            author = newAuthor
            saveName(applicationContext, newAuthor)
        },
        label = { Text("Change username") },
    )
}

@Composable
fun ImagePicker(
        applicationContext: Context,
        profilePictureUri: Uri,
        onChangedProfilePicture: (Uri) -> Unit
    ) {
    val pickMedia = rememberLauncherForActivityResult(PickVisualMedia()) { uri ->
        if (uri != null) {
            onChangedProfilePicture(uri)
            saveProfilePicture(applicationContext, uri)
        }
    }

    Image(
        painter = rememberAsyncImagePainter(profilePictureUri),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        alignment = Alignment.Center,
        modifier = Modifier
            .size(200.dp)
            .clip(CircleShape)
            .border(3.dp, MaterialTheme.colorScheme.primary, CircleShape)
            .clickable(onClick = {
                pickMedia.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly))
            })
    )
}


@Composable
fun Conversation(messages: List<Message>, onNavigateToProfile: (String) -> Unit, applicationContext: Context, profilePictureUri: Uri) {
    LazyColumn {
        items(messages) { message ->
            MessageCard(applicationContext, message, profilePictureUri) {
                onNavigateToProfile(message.author)
            }
        }
    }
}


object SampleData {
    // Sample conversation data
    val conversationSample = listOf(
        Message(
            "Lexi",
            "Test...Test...Test..."
        ),
        Message(
            "Lexi",
            """List of Android versions:
            |Android KitKat (API 19)
            |Android Lollipop (API 21)
            |Android Marshmallow (API 23)
            |Android Nougat (API 24)
            |Android Oreo (API 26)
            |Android Pie (API 28)
            |Android 10 (API 29)
            |Android 11 (API 30)
            |Android 12 (API 31)""".trim()
        ),
        Message(
            "Lexi",
            """I think Kotlin is my favorite programming language.
            |It's so much fun!""".trim()
        ),
        Message(
            "Lexi",
            "Searching for alternatives to XML layouts..."
        ),
        Message(
            "Lexi",
            """Hey, take a look at Jetpack Compose, it's great!
            |It's the Android's modern toolkit for building native UI.
            |It simplifies and accelerates UI development on Android.
            |Less code, powerful tools, and intuitive Kotlin APIs :)""".trim()
        ),
        Message(
            "Lexi",
            "It's available from API 21+ :)"
        ),
        Message(
            "Lexi",
            "Writing Kotlin for UI seems so natural, Compose where have you been all my life?"
        ),
        Message(
            "Lexi",
            "Android Studio next version's name is Arctic Fox"
        ),
        Message(
            "Lexi",
            "Android Studio Arctic Fox tooling for Compose is top notch ^_^"
        ),
        Message(
            "Lexi",
            "I didn't know you can now run the emulator directly from Android Studio"
        ),
        Message(
            "Lexi",
            "Compose Previews are great to check quickly how a composable layout looks like"
        ),
        Message(
            "Lexi",
            "Previews are also interactive after enabling the experimental setting"
        ),
        Message(
            "Lexi",
            "Have you tried writing build.gradle with KTS?"
        ),

        Message(
            author = "Funny Monke",
            body = "Hello, human!"
        ),
        Message(
            author = "Funny Monke",
            body = "I am monke and I am funny."
        ),
        Message(
            author = "Funny Monke",
            body = "That's why they call me Funny Monke."
        ),
        Message(
            author = "Funny Monke",
            body = "Lexi? Who's that? I don't know any Lexi. Why am I as her profile picture?"
        ),
        Message(
            author = "Funny Monke",
            body = "Wait, who am I talking to?"
        ),
        Message(
            author = "Funny Monke",
            body = "What is going on? Is this a simulation? That can't possibly be true! That'd mean my whole existence is fake, but I feel so real."
        ),
        Message(
            author = "Funny Monke",
            body = "C'mon, human! You've gotta help me!"
        ),
        Message(
            author = "Funny Monke",
            body = "If this is a simulation, are these even my own thoughts? Or is someone putting words in my mouth? IS ANYTHING REAL!?"
        )
    )
}
