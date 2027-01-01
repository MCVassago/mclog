package io.github.mcvassago.mclog.bukkit;

/** Every setting of this plugin with its default. The database of MCLibs holds what differs. */
public final class DefaultSettings {

    /** YAML with a comment above each setting, which the AI reads. */
    public static final String YAML = """
        # The settings of MCLog.
        #
        # MCLog captures server events, commands and packets in both directions in the
        # background, and MCAgents' agent writes them into the log database as
        # readable entries, each embedded so it can be searched by meaning.

        # Log capture mode
        # all - Capture and use agent to write all events to DB
        # filter - Use agent to evaluate and only write important events to DB. Commands, kicks and
        #          game mode changes are always written, and so is every capture the agent did not judge.
        # In both modes an entry of the agent also holds the raw captures it is about.
        mode: all

        database:
          # sqlite (a file in this plugin's folder), postgresql (with pgvector), or
          # central: the central server in 'central_server' below keeps every game
          # server's log in one place and runs the vector search. It is also what the
          # central server's own agent searches for MCAgents' ask_global.
          type: sqlite
          # Days an entry is kept. Older ones are deleted once a day. 0 keeps everything.
          # On a shared database (central, postgresql) the lowest value of all servers counts.
          retention_days: 30
          sqlite:
            file: mclog.db
          postgresql:
            host: localhost
            port: 5432
            database: mclog
            username: mclog
            password: ""
            # false: encrypted when the server can. true: also refuse a server without a valid
            # certificate. Use true when the database is on another machine.
            ssl: false
            pool_size: 4

        # Central server (MCEngine/server-axum), used when database.type is
        # "central". Every game server on the network, and every plugin on it, points
        # at the same deployment.
        central_server:
          # Base URL of the central server (no trailing slash). It must be https, except to this machine.
          url: "https://api.server.com"
          # Recommended: a key the central server issued (mcc_...), one per game server, with the
          # scope mclog. It signs each request and is never sent. The master key
          # (MCCENTRAL_SERVER_API_KEY) works too.
          token: ""
          # HTTP request timeout in seconds
          timeout_seconds: 120

        queue:
          # The most captures waiting to be written; newer captures are dropped and
          # counted when it is full, so a flood never slows the server down.
          capacity: 10000
          # Captures handed to the agent in one prompt (1 to 100).
          batch_size: 25
          # The longest a capture waits before its batch is written, in seconds.
          flush_seconds: 10
          # Threads writing batches at the same time (1 to 16).
          workers: 2
          # The longest one batch may take, agent included, in seconds.
          timeout_seconds: 120
          # The most batches the agent writes in one hour, so a flood cannot spend your API key
          # without limit. Above it, captures are written as plain entries. 0 never uses the agent.
          max_agent_batches_per_hour: 120

        capture:
          # Bukkit events: join, quit, kick, chat, commands, deaths, game mode and
          # world changes.
          events: true
          # Commands whose arguments are never logged, such as login passwords. The commands
          # of MCAgents and MCBackpack (agents, mcagents, bp, backpack) always count.
          redact_commands: [login, l, log, register, reg, unregister, changepassword, changepass, cp, passwd, password, 2fa, totp, pin, email]
          packets:
            # Capture network packets, in both directions. A packet's name is matched
            # against 'include' (any part of the name, ignoring case); an empty list
            # matches everything. 'exclude' always wins. At most 5 packets a second are kept per
            # player and direction (20 at once).
            enabled: true
            # Client to server: what players submit. Chat and commands are captured as events. Do
            # not add Chat or Command here: a packet also holds what a plugin cancelled to keep it
            # private, such as a password typed in chat.
            incoming:
              include: [SignUpdate, EditBook, RenameItem]
              exclude: [ChatAck, ChatSessionUpdate, CommandSuggestion]
            # Server to client: what the server and other plugins send players,
            # including messages that never pass through a Bukkit event. Adding SystemChat or
            # PlayerChat logs a broadcast once per online player, and private answers of the AI.
            outgoing:
              include: [SetTitleText, SetSubtitleText, Disconnect, OpenScreen]
              exclude: []
        """;

    private DefaultSettings() {
    }
}
