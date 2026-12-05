package dev.nextgram.plugin.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

import dev.nextgram.plugin.v1.PluginContext;
import dev.nextgram.plugin.v1.android.DeclarativeScreen;
import dev.nextgram.plugin.v1.android.DeclarativeSlot;
import dev.nextgram.plugin.v1.android.Navigation;
import dev.nextgram.plugin.v1.android.ScreenContext;
import dev.nextgram.plugin.v1.android.ScreenInsets;
import dev.nextgram.plugin.v1.android.ScreenKey;
import dev.nextgram.plugin.v1.android.SlotContext;
import dev.nextgram.plugin.v1.android.SlotKey;
import dev.nextgram.plugin.v1.android.SlotSpec;
import dev.nextgram.plugin.v1.host.AppearanceHost;
import dev.nextgram.plugin.v1.ui.declarative.UiNode;

@RunWith(AndroidJUnit4.class)
public class PluginRenderContainerDeviceTest {

    @Test
    public void screenContentAppearsAfterDelayedAttach() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
            try {
                Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
                Class<?> containerType = containerType();
                FrameLayout container = newContainer(containerType, context);

                DeclarativeScreenAdapter adapter = new DeclarativeScreenAdapter(new FastScreen());
                Field pending = DeclarativeScreenAdapter.class.getDeclaredField("pendingContainer");
                pending.setAccessible(true);
                pending.set(adapter, container);
                Method attach = DeclarativeScreenAdapter.class.getDeclaredMethod(
                        "attach", containerType, int.class, UiNode.class, ScreenContext.class);
                attach.setAccessible(true);
                attach.invoke(adapter, container, 0, UiNode.text("fast screen"),
                        new TestScreenContext(context));

                assertContent(container, "fast screen");
                FrameLayout host = new FrameLayout(context);
                host.addView(container);
                assertSame(host, container.getParent());
                assertContent(container, "fast screen");

                host.removeView(container);
                invokeNoArg(containerType, container, "cancel");
                assertFalse(showContent(containerType, container, new TextView(context)));
                assertEquals(0, container.getChildCount());
            } catch (ReflectiveOperationException error) {
                throw new AssertionError(error);
            }
        });
    }

    @Test
    public void slotContentAppearsAfterDelayedAttach() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
            try {
                Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
                Class<?> containerType = containerType();
                FrameLayout container = newContainer(containerType, context);

                DeclarativeSlotAdapter adapter = new DeclarativeSlotAdapter(new FastSlot());
                Method attach = DeclarativeSlotAdapter.class.getDeclaredMethod(
                        "attach", containerType, UiNode.class, SlotContext.class, String.class);
                attach.setAccessible(true);
                attach.invoke(adapter, container, UiNode.text("fast slot"),
                        new TestSlotContext(context), "test");

                assertContent(container, "fast slot");
                FrameLayout host = new FrameLayout(context);
                host.addView(container);
                assertSame(host, container.getParent());
                assertContent(container, "fast slot");

                host.removeView(container);
                invokeNoArg(containerType, container, "cancel");
                assertFalse(showContent(containerType, container, new TextView(context)));
                assertEquals(0, container.getChildCount());
            } catch (ReflectiveOperationException error) {
                throw new AssertionError(error);
            }
        });
    }

    private static void assertContent(FrameLayout container, String expected) {
        assertEquals(1, container.getChildCount());
        View child = container.getChildAt(0);
        assertTrue(child instanceof TextView);
        assertEquals(expected, ((TextView) child).getText().toString());
    }

    private static Class<?> containerType() throws ClassNotFoundException {
        return Class.forName("dev.nextgram.plugin.ui.PluginRenderContainer");
    }

    private static FrameLayout newContainer(Class<?> type, Context context)
            throws ReflectiveOperationException {
        Constructor<?> constructor = type.getDeclaredConstructor(Context.class);
        constructor.setAccessible(true);
        return (FrameLayout) constructor.newInstance(context);
    }

    private static boolean showContent(Class<?> type, Object target, View content)
            throws ReflectiveOperationException {
        Method method = type.getDeclaredMethod("showContent", View.class);
        method.setAccessible(true);
        return (Boolean) method.invoke(target, content);
    }

    private static void invokeNoArg(Class<?> type, Object target, String name)
            throws ReflectiveOperationException {
        Method method = type.getDeclaredMethod(name);
        method.setAccessible(true);
        method.invoke(target);
    }

    private static final class FastScreen implements DeclarativeScreen {

        @Override
        public UiNode createTree(ScreenContext context) {
            return UiNode.text("fast screen");
        }

        @Override
        public void onAction(String action, String nodeKey, Object value) {
        }

        @Override
        public void onResume() {
        }

        @Override
        public void onPause() {
        }

        @Override
        public void onDestroy() {
        }

        @Override
        public void onThemeChanged() {
        }

        @Override
        public boolean onBackPressed() {
            return false;
        }
    }

    private static final class FastSlot implements DeclarativeSlot {

        @Override
        public String id() {
            return "test";
        }

        @Override
        public UiNode createTree(SlotContext context) {
            return UiNode.text("fast slot");
        }

        @Override
        public SlotSpec spec() {
            return null;
        }

        @Override
        public void onAction(String action, String nodeKey, Object value) {
        }
    }

    private static final class TestScreenContext implements ScreenContext {

        private final Context context;

        private TestScreenContext(Context context) {
            this.context = context;
        }

        @Override
        public Context context() {
            return context;
        }

        @Override
        public PluginContext plugin() {
            return null;
        }

        @Override
        public AppearanceHost appearance() {
            return null;
        }

        @Override
        public int account() {
            return 0;
        }

        @Override
        public ScreenKey screenKey() {
            return null;
        }

        @Override
        public ScreenInsets insets() {
            return null;
        }

        @Override
        public float density() {
            return context.getResources().getDisplayMetrics().density;
        }

        @Override
        public float fontScale() {
            return context.getResources().getConfiguration().fontScale;
        }

        @Override
        public boolean isDark() {
            return false;
        }

        @Override
        public void requestLayout() {
        }

        @Override
        public void requestClose() {
        }

        @Override
        public Navigation navigation() {
            return null;
        }
    }

    private static final class TestSlotContext implements SlotContext {

        private final Context context;

        private TestSlotContext(Context context) {
            this.context = context;
        }

        @Override
        public Context context() {
            return context;
        }

        @Override
        public PluginContext plugin() {
            return null;
        }

        @Override
        public AppearanceHost appearance() {
            return null;
        }

        @Override
        public int account() {
            return 0;
        }

        @Override
        public SlotKey slotKey() {
            return null;
        }
    }
}
