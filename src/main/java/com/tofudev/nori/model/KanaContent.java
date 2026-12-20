package com.tofudev.nori.model;

public class KanaContent implements StudyContent {
    @Override public String audioPath() { return audioPath; }
    private final long cardId;
    private final String characterText;
    private final String reading;
    private final String exampleWord;
    private final String exampleMeaning;
    private final String audioPath;

    public KanaContent(long cardId, String characterText, String reading, String exampleWord, String exampleMeaning, String audioPath) {
        this.cardId = cardId;
        this.characterText = characterText;
        this.reading = reading;
        this.exampleWord = exampleWord;
        this.exampleMeaning = exampleMeaning;
        this.audioPath = audioPath;
    }

    public long getCardId() {
        return cardId;
    }

    public String getCharacterText() {
        return characterText;
    }

    public String getReading() {
        return reading;
    }

    public String getExampleWord() {
        return exampleWord;
    }

    public String getExampleMeaning() {
        return exampleMeaning;
    }

    public String getAudioPath() {
        return audioPath;
    }
}
