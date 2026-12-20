package com.tofudev.nori.model;

public record CardExample(long id, long cardId, String japaneseText, String reading,
                          String englishText, int sortOrder) {}
