package com.nitish.underwriting.intake;

/** How we ask the model for JSON. Request parameter for the Day 1 experiment only. */
public enum OutputMode {
    /** Schema as text in the prompt (Spring AI default, Day 3 style). */
    PROMPT,
    /** Schema in the provider's API field: constrained decoding. */
    NATIVE,
    /** Native + schema validation with self-correcting retries. */
    NATIVE_VALIDATED
}