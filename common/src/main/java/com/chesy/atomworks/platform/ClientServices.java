package com.chesy.atomworks.platform;

import com.chesy.atomworks.platform.services.IClientHelper;

public final class ClientServices {
    public static final IClientHelper CLIENT = Services.load(IClientHelper.class);

    private ClientServices() {
    }
}
