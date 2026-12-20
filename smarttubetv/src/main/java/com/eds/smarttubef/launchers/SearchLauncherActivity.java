package com.eds.smarttubef.launchers;

import android.os.Bundle;
import com.eds.smarttubef.common.app.presenters.SearchPresenter;
import com.eds.smarttubef.common.misc.MotherActivity;

public class SearchLauncherActivity extends MotherActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        SearchPresenter.instance(this).startSearch(null);

        finish();
    }
}
