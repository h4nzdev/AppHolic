package com.appholic.app;

import android.app.Application;

import com.appholic.app.data.MockDataRepository;

public class AppHolicApplication extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        MockDataRepository.init(this);
    }
}
