package org.thws.foodtracker.adapter.api.dto;

public final class EntryDtos {
    private EntryDtos() {}

    public static final class AddEntryRequest {
        public long foodId;
        public double amountGrams;
    }
}
