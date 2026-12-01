package com.example.lumina.core.ml

import org.junit.Assert.assertEquals
import org.junit.Test

class WordPieceTokenizerTest {

    private val vocab = mapOf(
        "[UNK]" to 0,
        "https" to 1,
        ":" to 2,
        "/" to 3,
        "example" to 4,
        "." to 5,
        "com" to 6,
        "log" to 7,
        "##in" to 8
    )

    @Test
    fun tokenize_splitsUrlPunctuationAndSubwords() {
        val tokenizer = WordPieceTokenizer(vocab)
        val tokens = tokenizer.tokenize("https://example.com/login")
        assertEquals(
            listOf("https", ":", "/", "/", "example", ".", "com", "/", "log", "##in"),
            tokens
        )
        assertEquals(
            listOf(1, 2, 3, 3, 4, 5, 6, 3, 7, 8),
            tokenizer.convertTokensToIds(tokens)
        )
    }

    @Test
    fun tokenize_unknownTokenMapsToUnk() {
        val tokenizer = WordPieceTokenizer(vocab)
        val tokens = tokenizer.tokenize("unknown")
        assertEquals(listOf("[UNK]"), tokens)
        assertEquals(listOf(0), tokenizer.convertTokensToIds(tokens))
    }
}
