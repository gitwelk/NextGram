/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.internal;

import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

public interface ViewFactoryFacade {

    TextView textView(String text);

    ImageView imageView();

    LinearLayout linearLayout(boolean vertical);

    View spacer(int heightDp);
}
