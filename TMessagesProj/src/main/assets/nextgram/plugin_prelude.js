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
  var timers = new Map();
  var timerSequence = 0;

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
      getMembers: function (account, dialogId, limit, offset) { return call("chats.getMembers", { account: account, dialogId: dialogId, limit: limit, offset: offset }); },
      permissions: function (account, dialogId) { return call("chats.permissions", { account: account, dialogId: dialogId }); },
      join: function (account, dialogId) { return call("chats.join", { account: account, dialogId: dialogId }); },
      leave: function (account, dialogId) { return call("chats.leave", { account: account, dialogId: dialogId }); },
      createGroup: function (request) { return call("chats.createGroup", request); },
      createChannel: function (request) { return call("chats.createChannel", request); }
    };
  }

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

  var storage = {
    get: function (key) { return call("storage.get", { key: key }); },
    set: function (key, value) { return call("storage.set", { key: key, value: value }); },
    remove: function (key) { return call("storage.remove", { key: key }); },
    has: function (key) { return call("storage.has", { key: key }); },
    keys: function () { return call("storage.keys", {}); },
    clear: function () { return call("storage.clear", {}); }
  };

  var logger = {
    debug: function (message) { syncCall("log", { level: "debug", message: String(message) }); },
    info: function (message) { syncCall("log", { level: "info", message: String(message) }); },
    warn: function (message) { syncCall("log", { level: "warn", message: String(message) }); },
    error: function (message, error) { syncCall("log", { level: "error", message: String(message) + (error ? ": " + String(error) : "") }); }
  };

  function schedule(id, delayMs, task, periodic, periodMs) {
    timers.set(id, task);
    var method = periodic ? "scheduler.every" : "scheduler.after";
    return call(method, { taskId: id, delayMs: delayMs, periodMs: periodMs }).catch(function (error) {
      timers.delete(id);
      throw error;
    });
  }

  var scheduler = {
    runOnMain: function (task) { return Promise.resolve().then(task); },
    runOnBackground: function (task) { return Promise.resolve().then(task); },
    after: function (delayMs, task) {
      var id = "t" + (++timerSequence);
      return schedule(id, delayMs, task, false, 0);
    },
    every: function (periodMs, task) {
      var id = "p" + (++timerSequence);
      return schedule(id, periodMs, task, true, periodMs);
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
    applyTheme: function (theme) { return call("appearance.applyTheme", theme); },
    resetTheme: function () { return call("appearance.resetTheme", {}); },
    themeColor: function (token, fallback) { return syncCall("appearance.themeColor", { token: token, fallback: fallback }); }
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
      return syncCall("settings.add", { id: entry.id, title: entry.title || "", icon: entry.icon || "", order: entry.order || 0 });
    },
    addMessageAction: function (action) {
      messageActions.set(action.id, action);
      return syncCall("contributions.messageAction", { id: action.id, title: action.title || "", permission: action.permission || "" });
    },
    addChatToolbarAction: function (action) {
      chatActions.set(action.id, action);
      return syncCall("contributions.chatAction", { id: action.id, title: action.title || "", permission: action.permission || "" });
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
    return { cancel: function () { screens.delete(key); syncCall("screens.remove", { key: key }); } };
  }, addSlot: function (key, handler) {
    var id = handler.id || "slot";
    slots.set(key + ":" + id, handler);
    syncCall("screens.addSlot", { key: key, id: id, order: handler.spec && handler.spec.order || 0, height: handler.spec && handler.spec.height || "wrap" });
    return { cancel: function () { slots.delete(key + ":" + id); syncCall("screens.removeSlot", { key: key, id: id }); } };
  } };

  var ui = { invalidate: function () { syncCall("ui.invalidate", {}); }, page: function (request) { return call("ui.page", request); } };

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
    storage: storage,
    scheduler: scheduler,
    logger: logger,
    contributions: contributions,
    navigation: navigation,
    ui: ui,
    screens: screenList,
    overlays: overlayList,
    appearance: appearance,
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
    messages: function () { return Promise.resolve(messages()); },
    chats: function () { return Promise.resolve(chats()); },
    chatAdmin: function () { return Promise.resolve(chatAdmin()); },
    automation: function () { return Promise.resolve(automation()); },
    require: function (token) {
      if (token && token.key === "resources") { return resources; }
      throw new Error("E_UNSUPPORTED: host token " + (token && token.key));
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
      : surface === "overlay" ? overlays.get(id) : screens.get(id);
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
      if (messageAction && messageAction.onSelect) {
        messageAction.onSelect(value);
      }
      return;
    }
    if (surface === "chat_action") {
      var chatAction = chatActions.get(action);
      if (chatAction && chatAction.onSelect) {
        chatAction.onSelect(value);
      }
      return;
    }
    var handler = surface === "slot" ? slots.get(id) : screens.get(id);
    if (handler && handler.onAction) {
      handler.onAction(action, nodeKey || undefined, value);
    }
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
