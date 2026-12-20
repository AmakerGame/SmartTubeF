package com.eds.smarttubef.common.app.presenters.dialogs.menu.providers.channelgroup;

import android.content.Context;

import androidx.annotation.NonNull;

import com.eds.smarttubef.common.R;
import com.eds.smarttubef.common.app.models.data.Video;
import com.eds.smarttubef.common.app.presenters.AppDialogPresenter;
import com.eds.smarttubef.common.app.presenters.BrowsePresenter;
import com.eds.smarttubef.common.app.presenters.dialogs.menu.VideoMenuPresenter.VideoMenuCallback;
import com.eds.smarttubef.common.app.presenters.dialogs.menu.providers.ContextMenuProvider;
import com.eds.smarttubef.common.utils.AppDialogUtil;

public class RemoveGroupMenuProvider extends ContextMenuProvider {
    private final ChannelGroupServiceWrapper mService;

    public RemoveGroupMenuProvider(@NonNull Context context, int idx) {
        super(context, idx);
        mService = ChannelGroupServiceWrapper.instance(context);
    }

    @Override
    public int getTitleResId() {
        return R.string.unpin_group_from_sidebar;
    }

    @Override
    public void onClicked(Video item, VideoMenuCallback callback) {
        AppDialogUtil.showConfirmationDialog(getContext(), getContext().getString(R.string.unpin_group_from_sidebar), () -> {
            mService.removeChannelGroup(
                    mService.findChannelGroupById(item.channelGroupId)
            );
            BrowsePresenter.instance(getContext()).unpinItem(item);
            AppDialogPresenter.instance(getContext()).closeDialog();
        });
    }

    @Override
    public boolean isEnabled(Video item) {
        return item != null && item.channelGroupId != null;
    }

    @Override
    public int getMenuType() {
        return MENU_TYPE_SECTION;
    }
}
