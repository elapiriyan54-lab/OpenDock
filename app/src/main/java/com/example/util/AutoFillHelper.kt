package com.example.util

import org.json.JSONObject
import java.net.URI

enum class AutoFillStatus {
    FILLED,
    FILLED_SUBMITTED,
    FILLED_CAPTCHA_DETECTED,
    NO_PASSWORD_FIELD,
    ORIGIN_MISMATCH,
    ERROR
}

object AutoFillHelper {

    /**
     * Extracts a normalized exact origin (`scheme://host` or `scheme://host:port` for non-default ports).
     * Strictly accepts only `http` and `https`.
     */
    fun extractOrigin(rawUrl: String?): String? {
        if (rawUrl.isNullOrBlank()) return null
        if (!UrlValidator.isSafeHttpUrl(rawUrl)) return null
        return try {
            val uri = URI(rawUrl.trim())
            val scheme = uri.scheme?.lowercase() ?: return null
            if (scheme != "http" && scheme != "https") return null
            val host = uri.host?.lowercase() ?: return null
            val port = uri.port
            val isDefaultPort = (scheme == "https" && port == 443) ||
                (scheme == "http" && port == 80) ||
                port == -1
            if (isDefaultPort) {
                "$scheme://$host"
            } else {
                "$scheme://$host:$port"
            }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Returns true ONLY when both URLs are valid http/https URLs sharing the exact same
     * scheme, normalized host, and effective port (blocks third-party redirects & subdomains).
     */
    fun isExactSameOrigin(savedUrl: String?, currentUrl: String?): Boolean {
        val savedOrigin = extractOrigin(savedUrl) ?: return false
        val currentOrigin = extractOrigin(currentUrl) ?: return false
        return savedOrigin == currentOrigin
    }

    /**
     * Builds a guarded, JSON-escaped JavaScript helper that:
     * 1. Re-verifies window.location.origin inside the page context.
     * 2. Finds a visible input[type="password"] first.
     * 3. Finds the matching username/email input.
     * 4. Sets values via native input setter + dispatches bubbling input/change events.
     * 5. Detects CAPTCHA/OTP/2FA elements and skips auto-submit when present.
     */
    fun buildAutoFillScript(
        expectedOrigin: String,
        username: String,
        password: String,
        autoSubmit: Boolean
    ): String {
        val originJson = quoteJsString(expectedOrigin)
        val userJson = quoteJsString(username)
        val passJson = quoteJsString(password)
        val submitFlag = if (autoSubmit) "true" else "false"

        return """
(function() {
  try {
    var expectedOrigin = $originJson;
    if (!window.location || window.location.origin !== expectedOrigin) {
      return "origin_mismatch";
    }
    var isVisible = function(el) {
      if (!el || el.disabled || el.readOnly) return false;
      var style = window.getComputedStyle(el);
      if (style.display === 'none' || style.visibility === 'hidden' || style.opacity === '0') return false;
      var rect = el.getBoundingClientRect();
      return rect.width > 0 && rect.height > 0;
    };
    var setNativeValue = function(el, value) {
      var descriptor = Object.getOwnPropertyDescriptor(window.HTMLInputElement.prototype, 'value');
      if (descriptor && descriptor.set) {
        descriptor.set.call(el, value);
      } else {
        el.value = value;
      }
      el.dispatchEvent(new Event('input', { bubbles: true }));
      el.dispatchEvent(new Event('change', { bubbles: true }));
    };

    var passwordInputs = Array.prototype.slice.call(
      document.querySelectorAll('input[type="password"]')
    ).filter(isVisible);

    if (passwordInputs.length === 0) {
      return "no_password_field";
    }
    var passEl = passwordInputs[0];
    var form = passEl.form || document;

    var userSelectors = [
      'input[type="email"]',
      'input[autocomplete="username"]',
      'input[autocomplete="email"]',
      'input[name*="user" i]',
      'input[name*="login" i]',
      'input[name*="email" i]',
      'input[id*="user" i]',
      'input[id*="login" i]',
      'input[id*="email" i]'
    ];
    var userEl = null;
    for (var i = 0; i < userSelectors.length; i++) {
      var candidates = Array.prototype.slice.call(form.querySelectorAll(userSelectors[i])).filter(function(el) {
        return el !== passEl && isVisible(el);
      });
      if (candidates.length > 0) {
        userEl = candidates[0];
        break;
      }
    }
    if (!userEl) {
      var allInputs = Array.prototype.slice.call(
        form.querySelectorAll('input[type="text"], input[type="email"], input[type="tel"], input:not([type])')
      ).filter(function(el) {
        return el !== passEl && isVisible(el);
      });
      for (var j = allInputs.length - 1; j >= 0; j--) {
        if (allInputs[j].compareDocumentPosition(passEl) & Node.DOCUMENT_POSITION_FOLLOWING) {
          userEl = allInputs[j];
          break;
        }
      }
      if (!userEl && allInputs.length > 0) {
        userEl = allInputs[0];
      }
    }

    var userVal = $userJson;
    var passVal = $passJson;
    if (userEl && userVal) {
      setNativeValue(userEl, userVal);
    }
    if (passVal) {
      setNativeValue(passEl, passVal);
    }

    var hasCaptchaOrOtp = !!(
      document.querySelector('iframe[src*="recaptcha" i], iframe[src*="hcaptcha" i], iframe[src*="turnstile" i], iframe[src*="captcha" i]') ||
      document.querySelector('.g-recaptcha, .h-captcha, .cf-turnstile, [data-sitekey]') ||
      document.querySelector('input[autocomplete="one-time-code"], input[name*="otp" i], input[name*="totp" i], input[name*="2fa" i], input[name*="mfa" i], input[name*="captcha" i], input[id*="otp" i], input[id*="captcha" i]')
    );

    if (hasCaptchaOrOtp) {
      return "filled_captcha_detected";
    }

    if ($submitFlag && passVal) {
      var submitBtn = form.querySelector('button[type="submit"], input[type="submit"], button[name*="login" i], button[id*="login" i], button[id*="submit" i]');
      if (submitBtn && isVisible(submitBtn)) {
        submitBtn.click();
        return "filled_submitted";
      } else if (passEl.form && typeof passEl.form.requestSubmit === 'function') {
        passEl.form.requestSubmit();
        return "filled_submitted";
      }
    }
    return "filled";
  } catch (e) {
    return "error";
  }
})();
        """.trimIndent()
    }

    private fun quoteJsString(value: String): String {
        return JSONObject.quote(value)
            .replace("\u2028", "\\u2028")
            .replace("\u2029", "\\u2029")
            .replace("<", "\\u003C")
            .replace(">", "\\u003E")
    }

    fun parseResult(rawResult: String?): AutoFillStatus {
        val cleaned = rawResult?.trim()?.trim('"')?.lowercase() ?: return AutoFillStatus.ERROR
        return when (cleaned) {
            "filled" -> AutoFillStatus.FILLED
            "filled_submitted" -> AutoFillStatus.FILLED_SUBMITTED
            "filled_captcha_detected" -> AutoFillStatus.FILLED_CAPTCHA_DETECTED
            "no_password_field" -> AutoFillStatus.NO_PASSWORD_FIELD
            "origin_mismatch" -> AutoFillStatus.ORIGIN_MISMATCH
            else -> AutoFillStatus.ERROR
        }
    }
}
