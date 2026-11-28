package com.telegramfeed.core.model

// ---------------------------------------------------------------------------
// FilterRule
// ---------------------------------------------------------------------------

/**
 * A user-defined content filter that hides messages matching a [pattern].
 *
 * @property accountId  [Account.localAccountId] that owns this rule.
 * @property ruleId     Stable UUID assigned at creation.
 * @property scope      Which part of the message hierarchy this rule applies to.
 * @property kind       How [pattern] is interpreted during matching.
 * @property pattern    The filter expression (plain word, phrase, or domain string).
 * @property enabled    When false the rule is stored but never evaluated.
 */
data class FilterRule(
    val accountId: String,
    val ruleId: String,
    val scope: FilterScope,
    val kind: FilterKind,
    val pattern: String,
    val enabled: Boolean,
)

// ---------------------------------------------------------------------------
// FilterScope
// ---------------------------------------------------------------------------

/**
 * Defines the breadth of the message hierarchy to which a [FilterRule] applies.
 */
enum class FilterScope {
    /** Apply only to messages from a specific [Source]. */
    SOURCE,

    /** Apply to all messages within a specific [Category]. */
    CATEGORY,

    /** Apply globally across the entire feed for this account. */
    GLOBAL,
}

// ---------------------------------------------------------------------------
// FilterKind
// ---------------------------------------------------------------------------

/**
 * Specifies how the [FilterRule.pattern] is matched against message content.
 */
enum class FilterKind {
    /**
     * Match a single word (token) using case-insensitive whole-word comparison.
     * The pattern must not contain whitespace.
     */
    WORD,

    /**
     * Match an exact phrase (sequence of words) using case-insensitive substring
     * search within the message body.
     */
    PHRASE,

    /**
     * Match any URL whose registered domain equals or is a subdomain of the pattern.
     * Example pattern: `"example.com"` matches `https://sub.example.com/path`.
     */
    DOMAIN,
}
