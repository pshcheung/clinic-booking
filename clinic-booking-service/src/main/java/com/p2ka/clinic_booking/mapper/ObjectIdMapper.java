package com.p2ka.clinic_booking.mapper;

import org.bson.types.ObjectId;
import org.mapstruct.Named;

/** Shared conversions between MongoDB identifiers and API strings. */
public interface ObjectIdMapper {
    @Named("objectIdToString")
    default String objectIdToString(ObjectId id) {
        return id == null ? null : id.toHexString();
    }

    @Named("stringToObjectId")
    default ObjectId stringToObjectId(String id) {
        return id == null || id.isBlank() ? null : new ObjectId(id);
    }
}
