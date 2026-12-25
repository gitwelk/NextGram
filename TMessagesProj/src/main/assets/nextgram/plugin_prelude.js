(function () {
  var hostCall = globalThis.__ngp_call;
  var info = globalThis.__ngp_info || {};
  var screens = new Map();
  var slots = new Map();
  var overlays = new Map();
  var overlaySequence = 0;
  var settings = new Map();
  var messageActions = new Map();
  var chatActions = new Map();
  var messageMenus = new Map();
  var messageMenuSequence = 0;
  var customScreens = new Map();
  var customScreenSequence = 0;
  var appearanceListeners = [];
  var timers = new Map();
  var timerSequence = 0;

  function resolveText(value) {
    if (typeof value === "string") {
      return value;
    }
    if (value && typeof value === "object") {
      if (typeof value.default === "string") { return value.default; }
      if (typeof value.en === "string") { return value.en; }
      var keys = Object.keys(value);
      if (keys.length > 0 && typeof value[keys[0]] === "string") { return value[keys[0]]; }
    }
    return "";
  }

  function makeRegistration(id, onCancel) {
    var active = true;
    return {
      id: id,
      get active() { return active; },
      cancel: function () {
        if (!active) { return; }
        active = false;
        onCancel();
      }
    };
  }

  function parse(raw) {
    if (raw === undefined || raw === null || raw === "") {
      return undefined;
    }
    var value = JSON.parse(raw);
    if (value && value.__error) {
      throw new Error(value.__error.code + ": " + value.__error.message);
    }
    return value;
  }

  function call(method, payload) {
    try {
      return Promise.resolve(parse(hostCall(method, JSON.stringify(payload === undefined ? null : payload))));
    } catch (error) {
      return Promise.reject(error);
    }
  }

  function syncCall(method, payload) {
    return parse(hostCall(method, JSON.stringify(payload === undefined ? null : payload)));
  }

  var navigation = {
    openChat: function (dialogId) { return call("navigation.openChat", { dialogId: dialogId }); },
    openProfile: function (userId) { return call("navigation.openProfile", { userId: userId }); },
    openChatList: function () { return call("navigation.openChatList", {}); },
    openSettings: function () { return call("navigation.openSettings", {}); },
    openPluginSettings: function () { return call("navigation.openPluginSettings", {}); },
    openMainNavigation: function () { return call("navigation.openMainNavigation", {}); },
    openLink: function (url) { return call("navigation.openLink", { url: url }); },
    openUrl: function (url) { return call("navigation.openLink", { url: url }); },
    openScreen: function (screen, parameters) { return call("navigation.openScreen", { screen: screen, parameters: parameters }); },
    back: function () { return call("navigation.back", {}); }
  };

  function messages() {
    return {
      getMessage: function (account, dialogId, messageId) {
        return call("messages.getMessage", { account: account, dialogId: dialogId, messageId: messageId });
      },
      getMessages: function (account, dialogId, limit, offset) {
        return call("messages.getMessages", { account: account, dialogId: dialogId, limit: limit, offset: offset });
      },
      searchMessages: function (account, dialogId, query, limit) {
        return call("messages.searchMessages", { account: account, dialogId: dialogId, query: query, limit: limit });
      },
      sendText: function (request) { return call("messages.sendText", request); },
      sendMedia: function (request) { return call("messages.sendMedia", request); },
      editText: function (request) { return call("messages.editText", request); },
      deleteMessages: function (request) { return call("messages.deleteMessages", request); },
      forwardMessages: function (request) { return call("messages.forwardMessages", request); },
      sendReaction: function (request) { return call("messages.sendReaction", request); },
      markAsRead: function (account, dialogId) { return call("messages.markAsRead", { account: account, dialogId: dialogId }); },
      sendTyping: function (account, dialogId) { return call("messages.sendTyping", { account: account, dialogId: dialogId }); },
      saveDraft: function (account, dialogId, text) { return call("messages.saveDraft", { account: account, dialogId: dialogId, text: text }); }
    };
  }

  function chats() {
    return {
      getDialog: function (account, dialogId) { return call("chats.getDialog", { account: account, dialogId: dialogId }); },
      getDialogs: function (account, limit, offset) { return call("chats.getDialogs", { account: account, limit: limit, offset: offset }); },
      searchDialogs: function (account, query, limit) { return call("chats.searchDialogs", { account: account, query: query, limit: limit }); },
      getDialogByUsername: function (account, username) { return call("chats.getDialogByUsername", { account: account, username: username }); },
      getMembers: function (account, dialogId, limit, offset) { return call("chats.getMembers", { account: account, dialogId: dialogId, limit: limit, offset: offset }); },
      permissions: function (account, dialogId) { return call("chats.permissions", { account: account, dialogId: dialogId }); },
      pinDialog: function (account, dialogId, pinned) { return call("chats.pinDialog", { account: account, dialogId: dialogId, pinned: pinned }); },
      muteDialog: function (account, dialogId, muteUntil) { return call("chats.muteDialog", { account: account, dialogId: dialogId, muteUntil: muteUntil }); },
      archiveDialog: function (account, dialogId, archived) { return call("chats.archiveDialog", { account: account, dialogId: dialogId, archived: archived }); },
      join: function (account, dialogId) { return call("chats.join", { account: account, dialogId: dialogId }); },
      leave: function (account, dialogId) { return call("chats.leave", { account: account, dialogId: dialogId }); },
      createGroup: function (request) { return call("chats.createGroup", request); },
      createChannel: function (request) { return call("chats.createChannel", request); }
    };
  }

  var host = info.host || { versionName: "", versionCode: 0, apiVersion: 1, androidSdk: 0 };

  var accounts = {
    list: function () { return call("accounts.list", {}); },
    current: function () { return call("accounts.current", {}); }
  };

  var users = {
    getUser: function (account, userId) { return call("users.getUser", { account: account, userId: userId }); },
    getCurrentUser: function (account) { return call("users.getCurrentUser", { account: account }); },
    getUsers: function (account, userIds) { return call("users.getUsers", { account: account, userIds: userIds }); },
    searchUsers: function (account, query, limit) { return call("users.searchUsers", { account: account, query: query, limit: limit }); },
    getUserBio: function (account, userId) { return call("users.getUserBio", { account: account, userId: userId }); }
  };

  function chatAdmin() {
    var methods = {
      deleteMessagesForAll: function (account, dialogId, messageIds) {
        return { account: account, dialogId: dialogId, messageIds: messageIds };
      },
      banMember: function (account, dialogId, userId, untilDate) {
        return { account: account, dialogId: dialogId, userId: userId, untilDate: untilDate };
      },
      unbanMember: function (account, dialogId, userId) {
        return { account: account, dialogId: dialogId, userId: userId };
      },
      kickMember: function (account, dialogId, userId) {
        return { account: account, dialogId: dialogId, userId: userId };
      },
      muteMember: function (account, dialogId, userId, untilDate) {
        return { account: account, dialogId: dialogId, userId: userId, untilDate: untilDate };
      },
      unmuteMember: function (account, dialogId, userId) {
        return { account: account, dialogId: dialogId, userId: userId };
      },
      promoteMember: function (account, dialogId, userId, rights) {
        return { account: account, dialogId: dialogId, userId: userId, rights: rights };
      },
      demoteMember: function (account, dialogId, userId) {
        return { account: account, dialogId: dialogId, userId: userId };
      },
      restrictMember: function (account, dialogId, userId, rights) {
        return { account: account, dialogId: dialogId, userId: userId, rights: rights };
      },
      pinMessage: function (account, dialogId, messageId, pin) {
        return { account: account, dialogId: dialogId, messageId: messageId, pin: pin };
      },
      setTitle: function (account, dialogId, title) {
        return { account: account, dialogId: dialogId, title: title };
      },
      setDescription: function (account, dialogId, description) {
        return { account: account, dialogId: dialogId, description: description };
      },
      setPhoto: function (account, dialogId, photo) {
        return { account: account, dialogId: dialogId, photo: photo };
      },
      setSlowMode: function (account, dialogId, seconds) {
        return { account: account, dialogId: dialogId, seconds: seconds };
      },
      createInviteLink: function (account, dialogId, request) {
        var payload = Object.assign({ account: account, dialogId: dialogId }, request || {});
        return payload;
      },
      revokeInviteLink: function (account, dialogId, link) {
        return { account: account, dialogId: dialogId, link: link };
      },
      getInviteLinks: function (account, dialogId) {
        return { account: account, dialogId: dialogId };
      },
      clearHistory: function (account, dialogId) {
        return { account: account, dialogId: dialogId };
      },
      deleteChat: function (account, dialogId) {
        return { account: account, dialogId: dialogId };
      }
    };
    var api = {};
    Object.keys(methods).forEach(function (name) {
      api[name] = function () {
        return call("chatAdmin." + name, methods[name].apply(null, arguments));
      };
    });
    return api;
  }

  function automation() {
    return {
      addRule: function (rule) { return call("automation.addRule", rule); },
      rules: function () { return call("automation.rules", {}); },
      setRuleEnabled: function (ruleId, enabled) { return call("automation.setRuleEnabled", { ruleId: ruleId, enabled: enabled }); },
      removeRule: function (ruleId) { return call("automation.removeRule", { ruleId: ruleId }); },
      runRule: function (ruleId) { return call("automation.runRule", { ruleId: ruleId }); }
    };
  }

  function makeStorage(accountId) {
    function withAccount(payload) {
      if (accountId !== undefined && accountId !== null) {
        return Object.assign({ account: accountId }, payload);
      }
      return payload;
    }
    return {
      get: function (key) { return call("storage.get", withAccount({ key: key })); },
      set: function (key, value) { return call("storage.set", withAccount({ key: key, value: value })); },
      remove: function (key) { return call("storage.remove", withAccount({ key: key })); },
      has: function (key) { return call("storage.has", withAccount({ key: key })); },
      keys: function () { return call("storage.keys", withAccount({})); },
      clear: function () { return call("storage.clear", withAccount({})); }
    };
  }

  var storage = Object.assign(makeStorage(null), {
    account: function (accountId) { return makeStorage(accountId); }
  });

  var logger = {
    debug: function (message) { syncCall("log", { level: "debug", message: String(message) }); },
    info: function (message) { syncCall("log", { level: "info", message: String(message) }); },
    warn: function (message) { syncCall("log", { level: "warn", message: String(message) }); },
    error: function (message, error) { syncCall("log", { level: "error", message: String(message) + (error ? ": " + String(error) : "") }); }
  };

  function schedule(id, delayMs, taskOrEvent, periodic, periodMs, payload) {
    if (typeof taskOrEvent === "function") {
      timers.set(id, taskOrEvent);
    } else if (typeof taskOrEvent === "string") {
      timers.set(id, function () {
        for (var i = 0; i < globalThis.__ngp_listeners.length; i++) {
          var item = globalThis.__ngp_listeners[i];
          if (item.type === taskOrEvent && item.listener) {
            item.listener(payload);
          }
        }
      });
    }
    var method = periodic ? "scheduler.every" : "scheduler.after";
    return call(method, { taskId: id, delayMs: delayMs, periodMs: periodMs }).then(function () {
      return { id: id };
    }).catch(function (error) {
      timers.delete(id);
      throw error;
    });
  }

  var scheduler = {
    runOnMain: function (task) { return Promise.resolve().then(task); },
    runOnBackground: function (task) { return Promise.resolve().then(task); },
    after: function (delayMs, taskOrEvent, payload) {
      var id = "t" + (++timerSequence);
      return schedule(id, delayMs, taskOrEvent, false, 0, payload);
    },
    at: function (epochMs, taskOrEvent, payload) {
      var id = "t" + (++timerSequence);
      var delayMs = Math.max(0, epochMs - Date.now());
      return schedule(id, delayMs, taskOrEvent, false, 0, payload);
    },
    every: function (periodMs, taskOrEvent, payload) {
      var id = "p" + (++timerSequence);
      return schedule(id, periodMs, taskOrEvent, true, periodMs, payload);
    },
    cancel: function (id) {
      timers.delete(id);
      return call("scheduler.cancel", { taskId: id });
    },
    cancelAll: function () { timers.clear(); return call("scheduler.cancelAll", {}); }
  };

  var permissions = {
    isGranted: function (permission) {
      return (info.granted || []).indexOf(permission) >= 0;
    },
    require: function (permission) {
      if ((info.granted || []).indexOf(permission) < 0) {
        throw new Error("E_PERMISSION: " + permission);
      }
    },
    granted: function () { return (info.granted || []).slice(); }
  };

  var appearance = {
    blurStrength: function () { return call("appearance.blurStrength", {}); },
    setBlurStrength: function (value) { return call("appearance.setBlurStrength", { value: value }); },
    resetBlurStrength: function () { return call("appearance.resetBlurStrength", {}); },
    avatarShape: function () { return call("appearance.avatarShape", {}); },
    setAvatarShape: function (value) { return call("appearance.setAvatarShape", { value: value }); },
    resetAvatarShape: function () { return call("appearance.resetAvatarShape", {}); },
    mainNavigation: function () { return call("appearance.mainNavigation", {}); },
    setMainNavigation: function (style) { return call("appearance.setMainNavigation", style); },
    resetMainNavigation: function () { return call("appearance.resetMainNavigation", {}); },
    phoneDisplay: function () { return call("appearance.phoneDisplay", {}); },
    setPhoneDisplay: function (spec) { return call("appearance.setPhoneDisplay", spec || {}); },
    resetPhoneDisplay: function () { return call("appearance.resetPhoneDisplay", {}); },
    apply: function (theme) { return call("appearance.applyTheme", theme); },
    applyTheme: function (theme) { return call("appearance.applyTheme", theme); },
    reset: function () { return call("appearance.resetTheme", {}); },
    resetTheme: function () { return call("appearance.resetTheme", {}); },
    hasTheme: function () { return call("appearance.hasTheme", {}); },
    state: function () { return call("appearance.state", {}); },
    theme: function () { return appearanceSnapshot; },
    subscribe: function (listener) {
      appearanceListeners.push(listener);
      return function () {
        appearanceListeners = appearanceListeners.filter(function (candidate) { return candidate !== listener; });
      };
    },
    themeColor: function (token, fallback) { return syncCall("appearance.themeColor", { token: token, fallback: fallback }); },
    customColor: function (key, fallback) { return syncCall("appearance.customColor", { key: key, fallback: fallback }); }
  };

  var privacy = {
    presenceMode: function () { return call("privacy.presenceMode", {}); },
    setPresenceMode: function (mode) { return call("privacy.setPresenceMode", { mode: mode }); },
    hideTyping: function () { return call("privacy.hideTyping", {}); },
    setHideTyping: function (hide) { return call("privacy.setHideTyping", { hide: !!hide }); },
    hideReadReceipts: function () { return call("privacy.hideReadReceipts", {}); },
    setHideReadReceipts: function (hide) { return call("privacy.setHideReadReceipts", { hide: !!hide }); },
    hideStoryViews: function () { return call("privacy.hideStoryViews", {}); },
    setHideStoryViews: function (hide) { return call("privacy.setHideStoryViews", { hide: !!hide }); },
    sendDelaySeconds: function () { return call("privacy.sendDelaySeconds", {}); },
    setSendDelaySeconds: function (seconds) { return call("privacy.setSendDelaySeconds", { seconds: seconds }); },
    goOfflineNow: function () { return call("privacy.goOfflineNow", {}); },
    goOnlineNow: function () { return call("privacy.goOnlineNow", {}); }
  };

  var deletedMessages = {
    config: function () { return call("deletedMessages.config", {}); },
    configure: function (config) { return call("deletedMessages.configure", config || {}); },
    stats: function () { return call("deletedMessages.stats", {}); },
    list: function (account, dialogId, offset, limit) {
      return call("deletedMessages.list", { account: account, dialogId: dialogId, offset: offset || 0, limit: limit || 50 });
    },
    search: function (account, query, offset, limit) {
      return call("deletedMessages.search", { account: account, query: query || "", offset: offset || 0, limit: limit || 50 });
    },
    delete: function (account, dialogId, messageId) {
      return call("deletedMessages.delete", { account: account, dialogId: dialogId, messageId: messageId });
    },
    clear: function () { return call("deletedMessages.clear", {}); }
  };

  var protectedContent = {
    isProtected: function (account, dialogId) {
      return call("protectedContent.isProtected", { account: account, dialogId: dialogId });
    },
    isProtectedMessage: function (account, dialogId, messageId) {
      return call("protectedContent.isProtectedMessage", { account: account, dialogId: dialogId, messageId: messageId });
    },
    saveMedia: function (account, dialogId, messageId) {
      return call("protectedContent.saveMedia", { account: account, dialogId: dialogId, messageId: messageId });
    },
    copyMessages: function (request) { return call("protectedContent.copyMessages", request || {}); }
  };

  var fonts = {
    applyFromUri: function (contentUri) { return call("fonts.applyFromUri", { contentUri: contentUri }); },
    restore: function () { return call("fonts.restore", {}); },
    clear: function () { return call("fonts.clear", {}); },
    hasStoredFont: function () { return call("fonts.hasStoredFont", {}); }
  };

  var wallpapers = {
    applyFromUri: function (contentUri, blur) {
      return call("wallpapers.applyFromUri", { contentUri: contentUri, blur: blur });
    },
    restore: function (blur) { return call("wallpapers.restore", { blur: blur }); },
    setBlur: function (blur) { return call("wallpapers.setBlur", { blur: blur }); },
    clear: function () { return call("wallpapers.clear", {}); },
    hasStoredWallpaper: function () { return call("wallpapers.hasStoredWallpaper", {}); },
    blur: function () { return call("wallpapers.blur", {}); }
  };

  var resources = {
    apply: function (value) { return call("resources.apply", value); },
    reset: function () { return call("resources.reset", {}); },
    isActive: function () { return call("resources.isActive", {}); },
    state: function () { return call("resources.state", {}); }
  };

  var http = {
    request: function (request) { return call("http.request", request); }
  };

  function mediaPlayer(value) {
    return {
      id: value.id,
      play: function () { return call("media.play", { id: value.id }); },
      pause: function () { return call("media.pause", { id: value.id }); },
      stop: function () { return call("media.stop", { id: value.id }); },
      release: function () { return call("media.release", { id: value.id }); },
      seek: function (positionMs) { return call("media.seek", { id: value.id, positionMs: positionMs }); },
      position: function () { return call("media.position", { id: value.id }); },
      duration: function () { return call("media.duration", { id: value.id }); },
      isPlaying: function () { return call("media.isPlaying", { id: value.id }); },
      setVolume: function (volume) { return call("media.setVolume", { id: value.id, volume: volume }); },
      state: function () { return call("media.state", { id: value.id }); },
      snapshot: function () { return call("media.snapshot", { id: value.id }); }
    };
  }

  function voiceRecording(value) {
    return {
      id: value.id,
      stop: function () { return call("media.recordStop", { id: value.id }); },
      cancel: function () { return call("media.recordCancel", { id: value.id }); },
      state: function () { return call("media.recordState", { id: value.id }); },
      elapsedMs: function () { return call("media.recordElapsed", { id: value.id }); },
      sizeBytes: function () { return call("media.recordSize", { id: value.id }); }
    };
  }

  var media = {
    pickFile: function (request) { return call("media.pickFile", request); },
    readAsset: function (path) { return call("media.readAsset", { path: path }); },
    sendPhoto: function (request) { return call("media.sendPhoto", request); },
    sendDocument: function (request) { return call("media.sendDocument", request); },
    sendVoice: function (request) { return call("media.sendVoice", request); },
    sendSticker: function (request) { return call("media.sendSticker", request); },
    openPlayer: function (request) {
      return call("media.openPlayer", request).then(mediaPlayer);
    },
    startVoiceRecording: function (request) {
      return call("media.recordStart", request).then(voiceRecording);
    },
    capturePhoto: function (request) { return call("media.capturePhoto", request || {}); },
    speak: function (request) { return call("media.speak", request); },
    stopSpeaking: function () { return call("media.stopSpeaking", {}); },
    isSpeaking: function () { return call("media.isSpeaking", {}); }
  };

  var notifications = {
    list: function (account) { return call("notifications.list", { account: account }); },
    cancel: function (account, id) { return call("notifications.cancel", { account: account, id: id }); },
    update: function (account, id, value) { return call("notifications.update", { account: account, id: id, value: value }); }
  };

  function subscribe(type, listener, priority) {
    var item = { type: type, listener: listener };
    globalThis.__ngp_listeners.push(item);
    syncCall("events.subscribe", { type: type, priority: String(priority || "NORMAL").toUpperCase() });
    return function () {
      globalThis.__ngp_listeners = globalThis.__ngp_listeners.filter(function (candidate) {
        return candidate !== item;
      });
      var remaining = globalThis.__ngp_listeners.some(function (candidate) {
        return candidate.type === type;
      });
      if (!remaining) {
        syncCall("events.unsubscribe", { type: type });
      }
    };
  }

  var events = {
    on: function (type, listenerOrPriority, maybeListener) {
      if (typeof listenerOrPriority === "function") {
        return subscribe(type, listenerOrPriority, "NORMAL");
      }
      return subscribe(type, maybeListener, listenerOrPriority);
    },
    subscribe: function (type, listener, priority) {
      return subscribe(type, listener, priority);
    }
  };

  function addOutgoing(interceptor) {
    globalThis.__ngp_outgoing = interceptor;
    syncCall("interceptors.outgoing", {});
    return function () {
      globalThis.__ngp_outgoing = null;
    };
  }

  function addNotification(interceptor) {
    globalThis.__ngp_notification = interceptor;
    syncCall("interceptors.notification", {});
    return function () {
      globalThis.__ngp_notification = null;
    };
  }

  var interceptors = {
    outgoing: addOutgoing,
    addOutgoingMessageInterceptor: addOutgoing,
    notification: addNotification,
    addNotificationInterceptor: addNotification
  };

  var nativeBridge = {
    call: function (name, args) { return call("native.call", { name: name, args: args }); }
  };

  var contributions = {
    addSettingsEntry: function (entry) {
      settings.set(entry.id, entry);
      syncCall("settings.add", {
        id: entry.id,
        title: resolveText(entry.title),
        subtitle: resolveText(entry.subtitle),
        icon: entry.icon || null,
        order: entry.order || 0
      });
      return makeRegistration(entry.id, function () {
        settings.delete(entry.id);
        syncCall("contributions.removeSettings", { id: entry.id });
      });
    },
    addMessageAction: function (action) {
      messageActions.set(action.id, action);
      syncCall("contributions.messageAction", {
        id: action.id,
        title: resolveText(action.title),
        icon: action.icon || null,
        permission: action.permission || ""
      });
      return makeRegistration(action.id, function () {
        messageActions.delete(action.id);
        syncCall("contributions.removeMessageAction", { id: action.id });
      });
    },
    addChatToolbarAction: function (action) {
      chatActions.set(action.id, action);
      syncCall("contributions.chatAction", {
        id: action.id,
        title: resolveText(action.title),
        icon: action.icon || null,
        permission: action.permission || ""
      });
      return makeRegistration(action.id, function () {
        chatActions.delete(action.id);
        syncCall("contributions.removeChatAction", { id: action.id });
      });
    },
    addMessageMenuProvider: function (provider) {
      var id = "menu-" + (++messageMenuSequence);
      messageMenus.set(id, provider);
      syncCall("contributions.messageMenu", { id: id });
      return makeRegistration(id, function () {
        messageMenus.delete(id);
        syncCall("contributions.removeMessageMenu", { id: id });
      });
    }
  };

  function screenContext(json) {
    return {
      key: json.key,
      dialogId: json.dialogId,
      slot: json.slot,
      surface: json.surface,
      insets: json.insets || {},
      density: json.density || 1,
      fontScale: json.fontScale || 1,
      isDark: !!json.isDark,
      layoutDirection: json.layoutDirection || "ltr",
      plugin: function () { return info; },
      appearance: function () { return appearanceSnapshot; },
      resources: function () { return resourceState; },
      navigation: function () { return navigation; },
      requestLayout: function () { syncCall("ui.invalidate", {}); }
    };
  }

  function overlayContext(json) {
    var id = json.id || "";
    return {
      id: id,
      spec: {
        id: id,
        width: json.width || 0,
        height: json.height || 0
      },
      insets: json.insets || {},
      density: json.density || 1,
      fontScale: json.fontScale || 1,
      isDark: !!json.isDark,
      layoutDirection: json.layoutDirection || "ltr",
      width: json.width || 0,
      height: json.height || 0,
      plugin: function () { return info; },
      appearance: function () { return appearanceSnapshot; },
      requestLayout: function () { syncCall("overlays.update", { id: id }); },
      dismiss: function () {
        overlays.delete(id);
        syncCall("overlays.hide", { id: id });
      }
    };
  }

  var overlayList = { show: function (spec) {
    var id = spec.id || ("overlay-" + (++overlaySequence));
    overlays.set(id, {
      create: spec.create,
      onAction: spec.onAction,
      onGesture: spec.onGesture
    });
    try {
      syncCall("overlays.show", {
        id: id,
        width: spec.width,
        height: spec.height,
        margin: spec.margin,
        anchor: spec.anchor,
        draggable: spec.draggable
      });
    } catch (error) {
      overlays.delete(id);
      throw error;
    }
    var active = true;
    var handle = {
      id: id,
      get active() { return active; },
      update: function () {
        if (active) {
          syncCall("overlays.update", { id: id });
        }
      },
      dismiss: function () {
        if (active) {
          active = false;
          overlays.delete(id);
          syncCall("overlays.hide", { id: id });
        }
      }
    };
    handle.close = handle.dismiss;
    return handle;
  } };

  var screenList = { replace: function (key, handler) {
    screens.set(key, handler);
    syncCall("screens.replace", { key: key });
    return makeRegistration(key, function () {
      screens.delete(key);
      syncCall("screens.remove", { key: key });
    });
  }, addSlot: function (key, handler) {
    var id = handler.id || "slot";
    slots.set(key + ":" + id, handler);
    syncCall("screens.addSlot", { key: key, id: id, order: handler.spec && handler.spec.order || 0, height: handler.spec && handler.spec.height || "wrap" });
    return makeRegistration(key + ":" + id, function () {
      slots.delete(key + ":" + id);
      syncCall("screens.removeSlot", { key: key, id: id });
    });
  }, openCustom: function (handler) {
    var id = "custom-" + (++customScreenSequence);
    customScreens.set(id, handler);
    return call("screens.openCustom", { id: id });
  } };

  var ui = {
    invalidate: function () { syncCall("ui.invalidate", {}); },
    page: function (request) { return call("ui.page", request); },
    showToast: function (text) { return call("ui.showToast", { text: String(text) }); },
    showBulletin: function (text) { return call("ui.showBulletin", { text: String(text) }); },
    showDialog: function (spec) { return call("ui.showDialog", spec || {}); },
    showConfirm: function (spec) { return call("ui.showConfirm", spec || {}); },
    showInput: function (options) { return call("ui.showInput", options || {}); },
    showChoice: function (options) { return call("ui.showChoice", options || {}); },
    pickChat: function (account, title) { return call("ui.pickChat", { account: account, title: title }); },
    copyToClipboard: function (text) { return call("ui.copyToClipboard", { text: String(text) }); }
  };

  var BASE64 = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/";
  function bytesToBase64(bytes) {
    var output = "";
    for (var index = 0; index < bytes.length; index += 3) {
      var first = bytes[index];
      var second = index + 1 < bytes.length ? bytes[index + 1] : 0;
      var third = index + 2 < bytes.length ? bytes[index + 2] : 0;
      output += BASE64.charAt(first >> 2);
      output += BASE64.charAt(((first & 3) << 4) | (second >> 4));
      output += index + 1 < bytes.length ? BASE64.charAt(((second & 15) << 2) | (third >> 6)) : "=";
      output += index + 2 < bytes.length ? BASE64.charAt(third & 63) : "=";
    }
    return output;
  }

  function base64ToBytes(text) {
    var clean = String(text || "").replace(/[^A-Za-z0-9+/]/g, "");
    var length = Math.floor(clean.length * 3 / 4);
    var bytes = new Uint8Array(length);
    var position = 0;
    for (var index = 0; index < clean.length; index += 4) {
      var a = BASE64.indexOf(clean.charAt(index));
      var b = BASE64.indexOf(clean.charAt(index + 1));
      var c = index + 2 < clean.length ? BASE64.indexOf(clean.charAt(index + 2)) : -1;
      var d = index + 3 < clean.length ? BASE64.indexOf(clean.charAt(index + 3)) : -1;
      if (position < length) { bytes[position++] = (a << 2) | (b >> 4); }
      if (c >= 0 && position < length) { bytes[position++] = ((b & 15) << 4) | (c >> 2); }
      if (d >= 0 && position < length) { bytes[position++] = ((c & 3) << 6) | d; }
    }
    return bytes.subarray(0, position);
  }

  var files = {
    list: function (path, options) {
      options = options || {};
      return call("files.list", { path: path || "", offset: options.offset || 0, limit: options.limit || 0 });
    },
    read: function (path) { return call("files.read", { path: path }).then(base64ToBytes); },
    write: function (path, data) {
      return call("files.write", { path: path, dataBase64: bytesToBase64(data || new Uint8Array(0)) });
    },
    delete: function (path) { return call("files.delete", { path: path }); },
    stat: function (path) { return call("files.stat", { path: path }); },
    mkdir: function (path) { return call("files.mkdir", { path: path }); },
    usage: function () { return call("files.usage", {}); }
  };

  var clipboard = {
    read: function () { return call("clipboard.read", {}); },
    write: function (text) { return call("clipboard.write", { text: String(text) }); }
  };

  var location = {
    lastKnown: function () { return call("location.lastKnown", {}); },
    requestCurrent: function (request) { return call("location.requestCurrent", { request: request || {} }); }
  };

  var contacts = {
    list: function (options) {
      options = options || {};
      return call("contacts.list", { offset: options.offset || 0, limit: options.limit || 0 });
    }
  };

  var sockets = new Map();

  function socketObject(value, entry) {
    var connection = {
      id: value.id,
      sendText: function (text) { return call("webSockets.sendText", { id: value.id, text: String(text) }); },
      sendBinary: function (data) {
        return call("webSockets.sendBinary", { id: value.id, dataBase64: bytesToBase64(data || new Uint8Array(0)) });
      },
      close: function (code, reason) {
        return call("webSockets.close", { id: value.id, code: code === undefined ? 1000 : code, reason: reason || "" });
      }
    };
    Object.defineProperty(connection, "state", { get: function () { return entry.state; } });
    return connection;
  }

  var webSockets = {
    connect: function (request) {
      request = request || {};
      return call("webSockets.connect", {
        url: request.url,
        headers: request.headers,
        protocols: request.protocols
      }).then(function (value) {
        var entry = { listener: request.listener || {}, state: value.state || "CONNECTING", connection: null };
        entry.connection = socketObject(value, entry);
        sockets.set(value.id, entry);
        return entry.connection;
      });
    }
  };

  var ctx = {
    api: 1,
    plugin: info,
    host: host,
    storage: storage,
    scheduler: scheduler,
    logger: logger,
    contributions: contributions,
    navigation: navigation,
    ui: ui,
    screens: screenList,
    overlays: overlayList,
    appearance: appearance,
    privacy: privacy,
    deletedMessages: deletedMessages,
    protectedContent: protectedContent,
    fonts: fonts,
    wallpapers: wallpapers,
    resources: resources,
    permissions: permissions,
    events: events,
    interceptors: interceptors,
    http: http,
    media: media,
    notifications: notifications,
    files: files,
    clipboard: clipboard,
    location: location,
    contacts: contacts,
    webSockets: webSockets,
    native: nativeBridge,
    accounts: accounts,
    users: users,
    messages: function () { return Promise.resolve(messages()); },
    chats: function () { return Promise.resolve(chats()); },
    chatAdmin: function () { return Promise.resolve(chatAdmin()); },
    automation: function () { return Promise.resolve(automation()); },
    require: function (token) {
      var key = token && token.key;
      if (key === "resources") { return resources; }
      if (key === "appearance") { return appearance; }
      if (key === "privacy") { return privacy; }
      if (key === "deletedMessages") { return deletedMessages; }
      if (key === "protectedContent") { return protectedContent; }
      if (key === "fonts") { return fonts; }
      if (key === "wallpapers") { return wallpapers; }
      throw new Error("E_UNSUPPORTED: host token " + key);
    }
  };

  var appearanceSnapshot = { tokens: {}, dark: !!(info.dark) };
  var resourceState = { active: false, providerPluginId: "", kinds: [], appliedAt: 0 };
  globalThis.__ngp_listeners = [];
  globalThis.__ngp_outgoing = null;
  globalThis.__ngp_notification = null;

  globalThis.__ngp = {
    call: function (method, payload) { return call(method, JSON.parse(payload)); },
    emit: function (name, payload) { syncCall("events.emit", { name: name, payload: JSON.parse(payload) }); },
    log: function (level, message) { logger[level] ? logger[level](message) : logger.info(message); },
    ready: function () { }
  };

  globalThis.__ngp_boot_error = "";
  globalThis.__ngp_boot_status = function () {
    return globalThis.__ngp_boot_error;
  };
  globalThis.__ngp_boot = function () {
    if (!globalThis.__ngp_plugin__) {
      throw new Error("E_PAYLOAD: the bundle did not assign __ngp_plugin__");
    }
    var result = globalThis.__ngp_plugin__.onLoad
      ? globalThis.__ngp_plugin__.onLoad(ctx)
      : undefined;
    if (result && typeof result.then === "function") {
      result.then(null, function (error) {
        var detail = String(error);
        if (error && error.stack) {
          detail += "\n" + error.stack;
        }
        globalThis.__ngp_boot_error = detail;
      });
    }
    return result;
  };

  globalThis.__ngp_lifecycle = function (name, json) {
    var plugin = globalThis.__ngp_plugin__ || {};
    var args = json ? JSON.parse(json) : [];
    var fn = plugin[name];
    return fn ? fn.apply(plugin, args) : undefined;
  };

  globalThis.__ngp_render = function (surface, id, json) {
    var handler = surface === "slot"
      ? slots.get(id)
      : surface === "overlay"
        ? overlays.get(id)
        : (screens.get(id) || customScreens.get(id));
    if (!handler) {
      throw new Error("E_INVALID_ARGUMENT: no handler for " + id);
    }
    var context = surface === "overlay"
      ? overlayContext(JSON.parse(json))
      : screenContext(JSON.parse(json));
    return JSON.stringify(handler.create(context));
  };

  globalThis.__ngp_overlay_action = function (id, action, nodeKey, valueJson) {
    var handler = overlays.get(id);
    if (!handler) {
      return;
    }
    var value = valueJson ? JSON.parse(valueJson) : undefined;
    if (action === "__gesture") {
      if (handler.onGesture && value) {
        handler.onGesture(value.gesture, value.x, value.y);
      }
      return;
    }
    if (handler.onAction) {
      handler.onAction(action, nodeKey || undefined, value);
    }
  };

  globalThis.__ngp_action = function (surface, id, action, nodeKey, valueJson) {
    var value = valueJson ? JSON.parse(valueJson) : undefined;
    if (surface === "settings") {
      var entry = settings.get(id);
      if (entry && entry.onAction) {
        entry.onAction(action, value);
      }
      if (entry && entry.screen && entry.screen.onAction) {
        entry.screen.onAction(action, value);
      }
      return;
    }
    if (surface === "message_action") {
      var messageAction = messageActions.get(action);
      if (messageAction) {
        if (typeof messageAction.handler === "function") {
          messageAction.handler({ message: value, account: value ? value.account : 0 });
        } else if (typeof messageAction.onSelect === "function") {
          messageAction.onSelect(value);
        }
      }
      return;
    }
    if (surface === "chat_action") {
      var chatAction = chatActions.get(action);
      if (chatAction) {
        if (typeof chatAction.handler === "function") {
          chatAction.handler({
            account: value ? value.account : 0,
            dialogId: value ? value.dialogId : 0,
            dialog: value,
            selectedMessageIds: []
          });
        } else if (typeof chatAction.onSelect === "function") {
          chatAction.onSelect(value);
        }
      }
      return;
    }
    var handler = surface === "slot" ? slots.get(id) : (screens.get(id) || customScreens.get(id));
    if (handler && handler.onAction) {
      handler.onAction(action, nodeKey || undefined, value);
    }
  };

  globalThis.__ngp_message_menu = function (id, json) {
    var provider = messageMenus.get(id);
    if (!provider || typeof provider !== "function") {
      return "";
    }
    var context = json ? JSON.parse(json) : {};
    var spec = provider(context);
    return spec ? JSON.stringify(spec) : "";
  };

  globalThis.__ngp_settings_render = function (id, json) {
    var entry = settings.get(id);
    if (!entry || !entry.screen) {
      throw new Error("E_INVALID_ARGUMENT: no settings screen for " + id);
    }
    return JSON.stringify(entry.screen(screenContext(JSON.parse(json))));
  };

  globalThis.__ngp_intercept_outgoing = function (json) {
    var interceptor = globalThis.__ngp_outgoing;
    if (!interceptor) {
      return "";
    }
    var event = JSON.parse(json);
    var cancelled = false;
    var text = event.text;
    var message = {
      account: event.account,
      dialogId: event.dialogId,
      text: text,
      caption: event.caption || "",
      kind: event.kind || "TEXT",
      setText: function (value) { text = value; message.text = value; },
      cancel: function () { cancelled = true; }
    };
    var result = interceptor(message);
    if (result === null) {
      cancelled = true;
    } else if (result && typeof result === "object") {
      if (typeof result.text === "string") {
        text = result.text;
      }
      if (result.cancelled) {
        cancelled = true;
      }
    } else if (typeof message.text === "string") {
      text = message.text;
    }
    return JSON.stringify({ text: text, cancel: cancelled });
  };

  globalThis.__ngp_intercept_notification = function (json) {
    var interceptor = globalThis.__ngp_notification;
    if (!interceptor) {
      return "";
    }
    var event = JSON.parse(json);
    var cancelled = false;
    var title = event.title;
    var text = event.text;
    var channelId = event.channelId;
    var draft = {
      account: event.account,
      dialogId: event.dialogId,
      title: title,
      text: text,
      channelId: channelId,
      cancelled: false,
      cancel: function () { cancelled = true; draft.cancelled = true; }
    };
    var result = interceptor(draft);
    if (result === null) {
      cancelled = true;
    } else if (result && typeof result === "object") {
      if (typeof result.title === "string") {
        title = result.title;
      }
      if (typeof result.text === "string") {
        text = result.text;
      }
      if (typeof result.channelId === "string") {
        channelId = result.channelId;
      }
      if (result.cancelled) {
        cancelled = true;
      }
    } else {
      title = draft.title;
      text = draft.text;
      channelId = draft.channelId;
    }
    return JSON.stringify({ title: title, text: text, channelId: channelId, cancel: cancelled });
  };

  globalThis.__ngp_event = function (json) {
    var event = JSON.parse(json);
    if (event.type === "__scheduler") {
      var taskId = event.payload.taskId;
      var timer = timers.get(taskId);
      if (timer) {
        timer();
        if (taskId.charAt(0) === "t") {
          timers.delete(taskId);
        }
      }
      return;
    }
    if (event.type === "__websocket") {
      var socketEntry = sockets.get(event.payload.id);
      if (!socketEntry) {
        return;
      }
      var socketListener = socketEntry.listener || {};
      var socket = socketEntry.connection;
      if (event.payload.event === "open") {
        socketEntry.state = "OPEN";
        if (socketListener.onOpen) { socketListener.onOpen(socket); }
      } else if (event.payload.event === "text") {
        if (socketListener.onText) { socketListener.onText(socket, event.payload.text || ""); }
      } else if (event.payload.event === "binary") {
        if (socketListener.onBinary) { socketListener.onBinary(socket, base64ToBytes(event.payload.dataBase64)); }
      } else if (event.payload.event === "closed") {
        socketEntry.state = "CLOSED";
        sockets.delete(event.payload.id);
        if (socketListener.onClosed) { socketListener.onClosed(socket, event.payload.code || 0, event.payload.reason || ""); }
      } else if (event.payload.event === "failure") {
        socketEntry.state = "FAILED";
        sockets.delete(event.payload.id);
        if (socketListener.onFailure) { socketListener.onFailure(socket, event.payload.code || "E_NETWORK", event.payload.message || ""); }
      }
      return;
    }
    if (event.type === "theme_changed") {
      appearanceSnapshot.dark = !!(event.payload && event.payload.dark);
      for (var j = 0; j < appearanceListeners.length; j++) {
        appearanceListeners[j]();
      }
    }
    for (var i = 0; i < globalThis.__ngp_listeners.length; i++) {
      var item = globalThis.__ngp_listeners[i];
      if (item.type === event.type && item.listener) {
        item.listener(event.payload);
      }
    }
    if (event.type === "APP" && globalThis.__ngp_plugin__ && globalThis.__ngp_plugin__.onAppEvent) {
      globalThis.__ngp_plugin__.onAppEvent(event.payload);
    }
  };

  globalThis.__ngp_ready = true;
})();
