package com.airmouseremote;

import android.app.Application;

public class AirMouseApplication extends Application {
    
    private static NetworkService networkService;
    
    @Override
    public void onCreate() {
        super.onCreate();
        networkService = new NetworkService();
    }
    
    public static NetworkService getNetworkService() {
        if (networkService == null) {
            networkService = new NetworkService();
        }
        return networkService;
    }
}