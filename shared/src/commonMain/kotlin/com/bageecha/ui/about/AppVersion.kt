package com.bageecha.ui.about

import androidx.compose.runtime.Composable

/** Where the privacy policy is published (GitHub Pages, from docs/ in this repo). */
const val PRIVACY_POLICY_URL = "https://shyakdas.github.io/Bageecha/privacy-policy.html"

/** The installed app's version, like "1.2.0 (14)". */
@Composable
expect fun rememberAppVersion(): String
