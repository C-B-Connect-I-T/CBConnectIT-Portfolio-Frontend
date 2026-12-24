#!/bin/sh
# Starts a new version of the app, checks that it answers, and puts the previous version back when it
# doesn't. Jenkins runs it; it only needs Docker, so it can be tried on any computer.
#
# The previous container is stopped and kept as "<name>-previous" until the new one has answered.
set -eu

: "${CONTAINER_NAME:?}" "${IMAGE:?}" "${DOCKER_NETWORK:?}" "${EXPOSED_PORT:?}" "${SOURCE_ID:?}"

PREVIOUS="${CONTAINER_NAME}-previous"
SITE_URL="http://127.0.0.1:8081"
CHECK_SECONDS="${CHECK_SECONDS:-120}"

exists() {
    docker container inspect "$1" >/dev/null 2>&1
}

get() {
    docker exec "$CONTAINER_NAME" curl -fsS -m 10 "$@" 2>/dev/null
}

# Kobweb sends a fallback page with status 200 for anything it can't find, so the status alone says
# nothing. The home page must be a page of its own, and the site's script must really be JavaScript.
site_works() {
    home="$(get "$SITE_URL/")" || return 1
    [ "$home" != "$(get "$SITE_URL/no-such-page")" ] || return 1
    script="$(printf '%s\n' "$home" | sed -n 's/.*<script[^>]* src="\(\/[^"]*\.js\)".*/\1/p' | tail -n 1)"
    [ -n "$script" ] || return 1
    case "$(get -o /dev/null -w '%{content_type}' "$SITE_URL$script")" in
        *javascript*) return 0 ;;
    esac
    return 1
}

# Waits until the site in the container works
answers() {
    deadline=$(($(date +%s) + CHECK_SECONDS))
    while [ "$(date +%s)" -lt "$deadline" ]; do
        if site_works; then
            return 0
        fi
        # Docker starts a crashed app again and again: no need to wait for the full time then
        if [ "$(docker inspect -f '{{.RestartCount}}' "$CONTAINER_NAME")" -ge 3 ]; then
            echo "The app keeps crashing"
            return 1
        fi
        sleep 2
    done
    echo "No working site after ${CHECK_SECONDS} seconds"
    return 1
}

roll_back() {
    status=$?
    trap - EXIT
    trap '' INT TERM HUP
    set +e

    echo "✗ ${IMAGE} does not work"
    # An app that keeps crashing repeats itself: the first errors usually tell why
    echo "--- Its first errors:"
    docker logs "$CONTAINER_NAME" 2>&1 | grep -E 'Exception|ERROR|Caused by|^Message' | head -n 10
    echo "--- Its last lines:"
    docker logs --tail 50 "$CONTAINER_NAME" 2>&1

    if exists "$PREVIOUS"; then
        docker rm -f "$CONTAINER_NAME" >/dev/null 2>&1
        docker rename "$PREVIOUS" "$CONTAINER_NAME"
        docker start "$CONTAINER_NAME" >/dev/null
        # "latest" must not keep pointing at the broken version
        docker tag "$(docker inspect -f '{{.Image}}' "$CONTAINER_NAME")" "${IMAGE%:*}:latest"
        if answers; then
            echo "↩ The previous version is back and answers"
        else
            echo "‼ The previous version is back but does NOT answer: look at it now"
        fi
    elif [ "$replacing" = yes ]; then
        # Stopped, but not renamed yet
        docker start "$CONTAINER_NAME" >/dev/null
        echo "↩ The previous version was started again"
    else
        docker rm -f "$CONTAINER_NAME" >/dev/null 2>&1
        echo "There was no previous version to put back"
    fi

    [ "$status" -ne 0 ] || status=1
    exit "$status"
}

# Left behind when a deploy was cut off halfway, for example by a restart of the server. It is the last
# version that is known to work, so that is the one to go back to.
if exists "$PREVIOUS"; then
    echo "The last deploy was cut off: going back to the version before it first"
    docker rm -f "$CONTAINER_NAME" >/dev/null 2>&1 || true
    docker rename "$PREVIOUS" "$CONTAINER_NAME"
fi

replacing=no
trap roll_back EXIT
trap 'exit 130' INT
trap 'exit 143' TERM HUP

if exists "$CONTAINER_NAME"; then
    replacing=yes
    docker stop "$CONTAINER_NAME" >/dev/null
    docker rename "$CONTAINER_NAME" "$PREVIOUS"
fi

# The label says what the container was made from: Jenkins compares it to see if there is anything new
docker run -d \
    --label "source-id=$SOURCE_ID" \
    --name "$CONTAINER_NAME" \
    --network "$DOCKER_NETWORK" \
    -p "127.0.0.1:${EXPOSED_PORT}:8081" \
    --restart unless-stopped \
    --memory="512m" \
    --memory-reservation="256m" \
    --cpus="0.3" \
    "$IMAGE"

answers

trap - EXIT INT TERM HUP
echo "✓ ${IMAGE} answers"
if exists "$PREVIOUS"; then
    docker rm "$PREVIOUS" >/dev/null
fi
