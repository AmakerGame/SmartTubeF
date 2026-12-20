package com.eds.smarttubef.ui.browse.interfaces;

import com.eds.smarttubef.common.app.models.data.SettingsGroup;

public interface SettingsSection extends Section {
    void update(SettingsGroup items);
}
