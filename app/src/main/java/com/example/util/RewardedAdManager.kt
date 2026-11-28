package com.example.util

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.example.BuildConfig
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.RequestConfiguration
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

private const val AD_TAG = "RewardedAdManager"

enum class RewardedAdStatus {
    IDLE,
    LOADING,
    READY,
    SHOWING,
    FAILED
}

object RewardedAdManager {
    const val ADMOB_APP_ID = "ca-app-pub-1551769103103459~8348908972"
    const val REWARDED_TEST_AD_UNIT_ID = "ca-app-pub-1551769103103459/8985982037"
    const val GOOGLE_SAMPLE_REWARDED_AD_UNIT_ID = "ca-app-pub-3940256099942544/5224354917"
    private const val GOOGLE_SAMPLE_APP_ID = "ca-app-pub-3940256099942544~3347511713"
    const val DEFAULT_REWARD_CREDITS = 3

    private val mainHandler = Handler(Looper.getMainLooper())
    private val initScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var sdkInitialized = false

    @Volatile
    private var sdkInitializing = false

    private var rewardedAd: RewardedAd? = null
    private var activeAdUnitId: String = REWARDED_TEST_AD_UNIT_ID

    private val _adStatus = MutableStateFlow(RewardedAdStatus.IDLE)
    val adStatus: StateFlow<RewardedAdStatus> = _adStatus.asStateFlow()

    private val _lastError = MutableStateFlow<String?>(null)
    val lastError: StateFlow<String?> = _lastError.asStateFlow()

    private fun readManifestAppId(context: Context): String? = try {
        val appInfo = context.packageManager.getApplicationInfo(
            context.packageName,
            PackageManager.GET_META_DATA
        )
        appInfo.metaData?.getString("com.google.android.gms.ads.APPLICATION_ID")
    } catch (_: Exception) {
        null
    }

    fun initializeAndLoad(context: Context) {
        val appContext = context.applicationContext
        if (rewardedAd != null) {
            _adStatus.value = RewardedAdStatus.READY
            return
        }
        if (sdkInitialized) {
            if (_adStatus.value != RewardedAdStatus.LOADING) {
                loadRewardedAd(appContext)
            }
            return
        }
        if (sdkInitializing) return

        sdkInitializing = true
        _adStatus.value = RewardedAdStatus.LOADING
        _lastError.value = null

        initScope.launch {
            try {
                val requestConfig = RequestConfiguration.Builder()
                    .setTestDeviceIds(listOf(AdRequest.DEVICE_ID_EMULATOR))
                    .build()
                MobileAds.setRequestConfiguration(requestConfig)
                MobileAds.initialize(appContext) {
                    sdkInitialized = true
                    sdkInitializing = false
                    mainHandler.post {
                        loadRewardedAd(appContext, forceReload = true)
                    }
                }
            } catch (e: Exception) {
                Log.e(AD_TAG, "MobileAds initialization failed: ${e.message}", e)
                sdkInitialized = false
                sdkInitializing = false
                mainHandler.post {
                    _adStatus.value = RewardedAdStatus.FAILED
                    _lastError.value = e.localizedMessage ?: "AdMob initialization failed"
                }
            }
        }
    }

    fun loadRewardedAd(
        context: Context,
        useFallbackSampleUnit: Boolean = false,
        forceReload: Boolean = false
    ) {
        val appContext = context.applicationContext
        if (!sdkInitialized && !sdkInitializing) {
            initializeAndLoad(appContext)
            return
        }
        mainHandler.post {
            if (rewardedAd != null) {
                _adStatus.value = RewardedAdStatus.READY
                return@post
            }
            if (!useFallbackSampleUnit && !forceReload && _adStatus.value == RewardedAdStatus.LOADING) {
                return@post
            }

            val manifestAppId = readManifestAppId(appContext)
            val adUnitToLoad = when {
                useFallbackSampleUnit -> GOOGLE_SAMPLE_REWARDED_AD_UNIT_ID
                else -> REWARDED_TEST_AD_UNIT_ID
            }

            activeAdUnitId = adUnitToLoad
            _adStatus.value = RewardedAdStatus.LOADING
            _lastError.value = null

            try {
                val adRequest = AdRequest.Builder().build()
                RewardedAd.load(
                    appContext,
                    adUnitToLoad,
                    adRequest,
                    object : RewardedAdLoadCallback() {
                        override fun onAdLoaded(ad: RewardedAd) {
                            Log.d(AD_TAG, "Rewarded ad loaded ($adUnitToLoad)")
                            rewardedAd = ad
                            _adStatus.value = RewardedAdStatus.READY
                            _lastError.value = null
                        }

                        override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                            Log.w(
                                AD_TAG,
                                "Rewarded ad failed ($adUnitToLoad): ${loadAdError.message} [code=${loadAdError.code}]"
                            )
                            rewardedAd = null
                            val canFallbackToSample = !useFallbackSampleUnit &&
                                (BuildConfig.DEBUG || manifestAppId == GOOGLE_SAMPLE_APP_ID)
                            if (canFallbackToSample) {
                                Log.i(
                                    AD_TAG,
                                    "Falling back to Google sample test rewarded ad unit after load error (code ${loadAdError.code})."
                                )
                                loadRewardedAd(appContext, useFallbackSampleUnit = true, forceReload = true)
                            } else {
                                _adStatus.value = RewardedAdStatus.FAILED
                                _lastError.value =
                                    "${loadAdError.message} (code ${loadAdError.code}). Check internet connection and AdMob unit configuration."
                            }
                        }
                    }
                )
            } catch (e: Exception) {
                Log.e(AD_TAG, "RewardedAd.load exception: ${e.message}", e)
                rewardedAd = null
                _adStatus.value = RewardedAdStatus.FAILED
                _lastError.value = e.localizedMessage ?: "Failed to request rewarded ad"
            }
        }
    }

    fun showRewardedAd(
        activity: Activity,
        onRewardEarned: (Int) -> Unit,
        onRewardBanner: (Int) -> Unit,
        onStatusMessage: (String) -> Unit
    ) {
        mainHandler.post {
            val ad = rewardedAd
            if (ad == null) {
                val err = _lastError.value
                onStatusMessage(
                    if (!err.isNullOrBlank()) "Ad unavailable: $err. Retrying..."
                    else "Rewarded ad is still loading. Please try again in a moment."
                )
                loadRewardedAd(activity.applicationContext, forceReload = true)
                return@post
            }

            var earnedAmount: Int? = null
            _adStatus.value = RewardedAdStatus.SHOWING

            ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdDismissedFullScreenContent() {
                    rewardedAd = null
                    _adStatus.value = RewardedAdStatus.IDLE
                    earnedAmount?.let { amount ->
                        onRewardBanner(amount)
                    }
                    loadRewardedAd(activity.applicationContext, forceReload = true)
                }

                override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                    Log.w(AD_TAG, "Rewarded ad failed to show: ${adError.message}")
                    rewardedAd = null
                    _adStatus.value = RewardedAdStatus.FAILED
                    _lastError.value = adError.message
                    onStatusMessage("Could not display ad: ${adError.message}")
                    loadRewardedAd(activity.applicationContext, forceReload = true)
                }

                override fun onAdShowedFullScreenContent() {
                    rewardedAd = null
                }
            }

            ad.show(activity) { rewardItem ->
                val earned = if (rewardItem.amount > 0) rewardItem.amount else DEFAULT_REWARD_CREDITS
                Log.d(AD_TAG, "User earned reward from $activeAdUnitId: $earned (${rewardItem.type})")
                earnedAmount = earned
                mainHandler.post { onRewardEarned(earned) }
            }
        }
    }
}

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
