package com.chesy.atomworks.content.nuclear;

import com.chesy.atomworks.Constants;
import com.chesy.atomworks.network.Payload;
import com.chesy.atomworks.network.StreamCodec;

/** Tells a player how strong the radiation around them is. */
record ExposurePayload(float exposure) implements Payload {
    static final Type<ExposurePayload> TYPE = new Type<>(Constants.id("exposure"), StreamCodec.composite(StreamCodec.FLOAT, ExposurePayload::exposure, ExposurePayload::new));

    @Override
    public Type<ExposurePayload> type() {
        return TYPE;
    }
}
