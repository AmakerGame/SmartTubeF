package com.eds.smarttubef.presenter;

import android.content.Context;
import android.util.Pair;
import com.eds.smarttubef.common.prefs.MainUIData;
import com.eds.smarttubef.R;
import com.eds.smarttubef.ui.browse.video.GridFragmentHelper;

public class ShortsCardPresenter extends VideoCardPresenter {
    @Override
    protected Pair<Integer, Integer> getCardDimensPx(Context context) {
        return GridFragmentHelper.getCardDimensPx(context, R.dimen.shorts_card_width, R.dimen.shorts_card_height, MainUIData.instance(context).getVideoGridScale());
    }
}
