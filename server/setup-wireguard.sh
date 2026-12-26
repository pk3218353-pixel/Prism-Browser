#!/usr/bin/env bash
# Prism Browser - Self-Hosted WireGuard + AdGuard Home Exit Server Setup
# Run on any Ubuntu/Debian VPS or Raspberry Pi: sudo bash setup-wireguard.sh

set -euo pipefail

WG_PORT="${WG_PORT:-51820}"
WG_SUBNET="${WG_SUBNET:-10.66.66.1/24}"
CLIENT_IP="${CLIENT_IP:-10.66.66.2/32}"
SERVER_PUB_IP=$(curl -fsSL https://api.ipify.org)

apt-get update && apt-get install -y wireguard qrencode iptables

mkdir -p /etc/wireguard
chmod 700 /etc/wireguard

SERVER_PRIV=$(wg genkey)
SERVER_PUB=$(echo "$SERVER_PRIV" | wg pubkey)
CLIENT_PRIV=$(wg genkey)
CLIENT_PUB=$(echo "$CLIENT_PRIV" | wg pubkey)
DEFAULT_IFACE=$(ip route list default | awk '{print $5; exit}')

cat > /etc/wireguard/wg0.conf <<EOF
[Interface]
Address = ${WG_SUBNET}
ListenPort = ${WG_PORT}
PrivateKey = ${SERVER_PRIV}
PostUp = iptables -A FORWARD -i wg0 -j ACCEPT; iptables -t nat -A POSTROUTING -o ${DEFAULT_IFACE} -j MASQUERADE
PostDown = iptables -D FORWARD -i wg0 -j ACCEPT; iptables -t nat -D POSTROUTING -o ${DEFAULT_IFACE} -j MASQUERADE

[Peer]
PublicKey = ${CLIENT_PUB}
AllowedIPs = ${CLIENT_IP}
EOF

sed -i 's/#net.ipv4.ip_forward=1/net.ipv4.ip_forward=1/' /etc/sysctl.conf
sysctl -p

systemctl enable wg-quick@wg0
systemctl restart wg-quick@wg0

echo ""
echo "=== Paste this client config into Prism Browser -> VPN -> Add Profile ==="
echo ""
cat <<EOF
[Interface]
PrivateKey = ${CLIENT_PRIV}
Address = ${CLIENT_IP}
DNS = 94.140.14.14

[Peer]
PublicKey = ${SERVER_PUB}
Endpoint = ${SERVER_PUB_IP}:${WG_PORT}
AllowedIPs = 0.0.0.0/0, ::/0
PersistentKeepalive = 25
EOF
echo ""
