package slick.android

val emojiButton =
    slackPatch("Emoji button", "Replace the composer smiley with a button that can be long pressed.", "emoji_button") {
        execute {
            method("Lslack/services/composer/messagesendbar/widget/compose/ComposerToolbarKt;", "ToolbarPill") {
                it.returnType == "V" && it.parameterTypes.size == 9 &&
                    it.parameterTypes[5] == "Ljava/lang/String;" &&
                    it.parameterTypes[6] == "Lkotlin/jvm/functions/Function0;"
            }.run {
                // At least one local besides the nine parameters, for the result.
                check(registers > 9)
                intercept(
                    "invoke-static/range {p1 .. p7}, Lslick/android/EmojiKey;->compose(" +
                        "Ljava/lang/String;ZLjava/lang/Object;ZLjava/lang/String;Ljava/lang/Object;Ljava/lang/Object;)Z\n" +
                        "move-result v0",
                    "return-void",
                )
            }
        }
    }
