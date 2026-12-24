package com.chesy.atomworks.platform;

import com.chesy.atomworks.platform.services.IFluidHelper;
import com.chesy.atomworks.platform.services.INetworkHelper;
import com.chesy.atomworks.platform.services.IPlatformHelper;
import com.chesy.atomworks.platform.services.IRegistryHelper;
import com.chesy.atomworks.platform.services.IStorageHelper;

import java.util.ServiceLoader;

public final class Services {
    public static final IPlatformHelper PLATFORM = load(IPlatformHelper.class);
    public static final IRegistryHelper REGISTRY = load(IRegistryHelper.class);
    public static final IFluidHelper FLUIDS = load(IFluidHelper.class);
    public static final IStorageHelper STORAGE = load(IStorageHelper.class);
    public static final INetworkHelper NETWORK = load(INetworkHelper.class);

    private Services() {
    }

    public static <T> T load(Class<T> clazz) {
        return ServiceLoader.load(clazz, Services.class.getClassLoader())
            .findFirst()
            .orElseThrow(() -> new IllegalStateException("Missing service " + clazz.getName()));
    }
}
