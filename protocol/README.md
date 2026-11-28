# Mouse Lite protocol v1

Both transports carry the identical byte stream. Android opens the connection; Windows listens. ADB reverse maps Android loopback TCP port 47123 to Windows loopback TCP port 47123. Bluetooth uses secure RFCOMM with SDP UUID `d9b2e60a-8d45-4f79-a43b-40c52d614d2a`.

Every client packet consists of three little-endian signed 32-bit integers (`type`, `a`, `b`), 12 bytes total. First packet is HELLO. Server replies one byte `06` for acceptance, `00` for rejection. No events before acceptance.

| Type | Event | a | b |
|---|---|---|---|
| 1 | HELLO | 8-digit PC session code | version 1 |
| 2 | MOVE | relative X (-4096..4096) | relative Y (-4096..4096) |
| 3 | BUTTON | 1 left, 2 right, 3 middle | 1 down, 0 up |
| 4 | WHEEL | signed vertical wheel delta | signed horizontal delta |
| 5 | KEY | allowed Win32 virtual key | 1 down, 0 up |
| 6 | TEXT | UTF-16 code unit | 0 |
| 7 | RELEASE | 0 | 0 |
| 8 | PING | 0 | 0 |

Heartbeat every two seconds when no events; receiver closes after eight seconds without a complete packet. Only one active input client. Invalid packet or rate limit violation terminates the connection and releases held keys and buttons. Failed authentication throttled. Disconnect on PC rotates session code and shuts the connection; exit stops both listeners. The code is a local authorization mechanism, not a separate cryptographic session protocol. Bluetooth relies on OS link authentication/encryption; modern wireless ADB relies on ADB pairing/TLS. Legacy ADB TCP/IP is not encrypted and must be used only on a trusted isolated network. The program does not open a TCP LAN listener.
