package ru.vedamirs.exfa;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

final class DirectLink {
    private final ExfaPlugin plugin;
    private final Link link;
    private final Object writeLock = new Object();
    private volatile boolean running;
    private ServerSocket listen;
    private boolean loggedWait;
    private Socket socket;
    private DataOutputStream out;

    DirectLink(ExfaPlugin plugin, Link link) {
        this.plugin = plugin;
        this.link = link;
    }

    void start() {
        String peer = plugin.directPeer();
        int port = plugin.directPort();
        if (peer.isBlank() || port <= 0) {
            return;
        }
        int split = peer.lastIndexOf(':');
        if (split <= 0) {
            return;
        }
        String host = peer.substring(0, split);
        int remotePort;
        try {
            remotePort = Integer.parseInt(peer.substring(split + 1));
        } catch (NumberFormatException exception) {
            return;
        }
        running = true;
        Thread accept = new Thread(() -> acceptLoop(port), "exfa-link-accept");
        accept.setDaemon(true);
        accept.start();
        Thread connect = new Thread(() -> connectLoop(host, remotePort), "exfa-link-connect");
        connect.setDaemon(true);
        connect.start();
    }

    void close() {
        running = false;
        synchronized (writeLock) {
            closeSocket();
            if (listen != null) {
                try {
                    listen.close();
                } catch (IOException ignored) {
                }
            }
        }
    }

    boolean send(String body) {
        byte[] data = body.getBytes(StandardCharsets.UTF_8);
        if (data.length > 24000) {
            return false;
        }
        synchronized (writeLock) {
            if (out == null) {
                return false;
            }
            try {
                out.writeInt(data.length);
                out.write(data);
                out.flush();
                return true;
            } catch (IOException exception) {
                closeSocket();
                return false;
            }
        }
    }

    private void acceptLoop(int port) {
        try (ServerSocket server = new ServerSocket()) {
            server.setReuseAddress(true);
            server.bind(new InetSocketAddress(port));
            listen = server;
            plugin.getLogger().info("EXFA direct link listens on " + port);
            while (running) {
                Socket incoming = server.accept();
                adopt(incoming);
            }
        } catch (IOException exception) {
            if (running) {
                plugin.getLogger().warning("EXFA direct link port is closed: " + exception.getMessage());
            }
        }
    }

    private void connectLoop(String host, int port) {
        while (running) {
            if (!alive()) {
                try (Socket opened = new Socket()) {
                    opened.connect(new InetSocketAddress(host, port), 4000);
                    opened.setTcpNoDelay(true);
                    adopt(opened);
                    while (running && alive()) {
                        Thread.sleep(1000L);
                    }
                } catch (IOException exception) {
                    if (!loggedWait) {
                        loggedWait = true;
                        plugin.getLogger().info("EXFA direct link to " + host + ":" + port + " is not open yet");
                    }
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }
            try {
                Thread.sleep(5000L);
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                return;
            }
        }
    }

    private void adopt(Socket opened) {
        synchronized (writeLock) {
            if (!running || out != null) {
                try {
                    opened.close();
                } catch (IOException ignored) {
                }
                return;
            }
            try {
                opened.setTcpNoDelay(true);
                socket = opened;
                out = new DataOutputStream(new BufferedOutputStream(opened.getOutputStream()));
            } catch (IOException exception) {
                closeSocket();
                return;
            }
        }
        plugin.getLogger().info("EXFA direct link connected");
        loggedWait = false;
        read(opened);
    }

    private void read(Socket opened) {
        try (DataInputStream input = new DataInputStream(new BufferedInputStream(opened.getInputStream()))) {
            while (running && opened == socket) {
                int length = input.readInt();
                if (length < 0 || length > 24000) {
                    break;
                }
                byte[] data = input.readNBytes(length);
                if (data.length != length) {
                    break;
                }
                String body = new String(data, StandardCharsets.UTF_8);
                plugin.getServer().getScheduler().runTask(plugin, () -> link.deliver(body));
            }
        } catch (IOException ignored) {
        } finally {
            synchronized (writeLock) {
                if (socket == opened) {
                    closeSocket();
                }
            }
        }
    }

    private boolean alive() {
        synchronized (writeLock) {
            return socket != null && socket.isConnected() && !socket.isClosed();
        }
    }

    private void closeSocket() {
        if (socket != null) {
            try {
                socket.close();
            } catch (IOException ignored) {
            }
        }
        socket = null;
        out = null;
    }
}
