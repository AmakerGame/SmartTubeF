package com.eds.smarttubef.common.app.views;

import com.eds.smarttubef.common.app.models.playback.manager.PlayerManager;
import com.eds.smarttubef.common.app.models.playback.listener.PlayerEventListener;

public interface PlaybackView extends PlayerManager {
    void showProgressBar(boolean show);
}
