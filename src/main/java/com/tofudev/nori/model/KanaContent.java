package com.tofudev.nori.model;

public class KanaContent implements StudyContent {
    // Return the recording path for this content when available.
    @Override
    public String audioPath() {
        return audioPath;
    }

    private final long cardId;
    private final String characterText;
    private final String reading;
    private final String exampleWord;
    private final String exampleMeaning;
    private final String audioPath;

    // Initialize kana content with the supplied values.
    public KanaContent(long cardId, String characterText, String reading, String exampleWord, String exampleMeaning,
            String audioPath) {
        this.cardId = cardId;
        this.characterText = characterText;
        this.reading = reading;
        this.exampleWord = exampleWord;
        this.exampleMeaning = exampleMeaning;
        this.audioPath = audioPath;
    }

    // Return the card ID.
    public long getCardId() {
        return cardId;
    }

    // Return the character text.
    public String getCharacterText() {
        return characterText;
    }

    // Return the reading.
    public String getReading() {
        return reading;
    }

    // Return the example word.
    public String getExampleWord() {
        return exampleWord;
    }

    // Return the example meaning.
    public String getExampleMeaning() {
        return exampleMeaning;
    }

    // Return the audio path.
    public String getAudioPath() {
        return audioPath;
    }
}
