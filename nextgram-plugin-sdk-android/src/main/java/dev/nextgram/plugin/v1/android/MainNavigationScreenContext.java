package dev.nextgram.plugin.v1.android;

/**
 * Screen context for {@link ScreenKey#MAIN_NAVIGATION}.
 */
public interface MainNavigationScreenContext extends ScreenContext {

    MainTab currentTab();

    void selectTab(MainTab tab);

    void openChatList();

    void openSettings();

    void openProfile();
}
