package com.bunkernode.endlessgrid.core.ads

import android.app.Activity
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback

class AdManager(private val activity: Activity) {

    private var rewardedAd: RewardedAd? = null
    private var isLoading = false

    // ID de teste do Google para Rewarded Ads
    private val REWARDED_AD_ID = "ca-app-pub-3940256099942544/5224354917"

    init {
        loadRewardedAd()
    }

    fun loadRewardedAd() {
        if (isLoading || rewardedAd != null) return
        isLoading = true

        val adRequest = AdRequest.Builder().build()
        RewardedAd.load(activity, REWARDED_AD_ID, adRequest, object : RewardedAdLoadCallback() {
            override fun onAdFailedToLoad(adError: LoadAdError) {
                rewardedAd = null
                isLoading = false
            }

            override fun onAdLoaded(ad: RewardedAd) {
                rewardedAd = ad
                isLoading = false
            }
        })
    }

    fun showRewardedAd(onRewardEarned: () -> Unit) {
        rewardedAd?.let { ad ->
            ad.show(activity) { _ ->
                onRewardEarned()
                rewardedAd = null
                loadRewardedAd()
            }
        } ?: run {
            loadRewardedAd()
        }
    }
    
    fun isAdAvailable(): Boolean = rewardedAd != null
}