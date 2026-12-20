package com.eds.smarttubef.launchers;

import android.os.Bundle;
import com.liskovsoft.mediaserviceinterfaces.data.MediaGroup;
import com.eds.smarttubef.common.app.presenters.BrowsePresenter;
import com.eds.smarttubef.common.misc.MotherActivity;

public class SubscriptionsLauncherActivity extends MotherActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        BrowsePresenter.instance(this).selectSection(MediaGroup.TYPE_SUBSCRIPTIONS);

        finish();
    }
}
