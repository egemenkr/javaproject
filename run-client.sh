#!/usr/bin/env bash
# Launches a chat client (login screen). Run multiple times for multiple users.
cd "$(dirname "$0")"
java -cp out client.ClientMain
