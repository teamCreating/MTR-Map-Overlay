"""Exercise fullscreen maps in an already joined, isolated navigation QA client."""
import argparse
import json
from pathlib import Path
import time

from release_runtime_qa import cli, click_button, select_station, wait

HOSTS = {
    "ember": ("key.embersatlas.open_world_map", "WorldMapScreen"),
    "antique": ("key.antique_atlas.open", "AtlasScreen"),
    "xaero": ("gui.xaero_open_map", "GuiMap"),
    "journeymap": ("key.journeymap.map_toggle_alt", "Fullscreen"),
}


def check_host(host):
    key, screen = HOSTS[host]
    cli.call("resume")
    time.sleep(.5)
    cli.call("key", name=key)
    state = wait(lambda s: s["screen"].endswith((screen, "AboutDialog", "AboutScreen")), host, 15)
    if not state["screen"].endswith(screen):
        close = next(b for b in state["nativeButtons"] if b["label"] == "Close")
        cli.call("click", x=close["x"] + close["w"] / 2, y=close["y"] + close["h"] / 2)
    state = wait(lambda s: s["screen"].endswith(screen) and s["targets"], "visible landmarks", 15)
    if host in ("ember", "antique"):
        labels = state["labels"]
        controls = {b["label"] for b in state["buttons"]}
        switches = {labels["routes"], labels["tracks"]}
        menu = next(b for b in state["buttons"] if "MTR" in b["label"])
        if host == "antique":
            assert menu["x"] + menu["w"] < state["guiWidth"] / 2
            assert switches.isdisjoint(controls)
        else:
            assert switches <= controls
        click_button(menu["label"])
        layers = cli.capture(host + "-layers")
        assert switches <= {b["label"] for b in layers["buttons"]}
        if host == "antique":
            # Exercise both transitions using the same native bookmark and restore the user's switches.
            for key in ("routes", "tracks"):
                click_button(labels[key])
                click_button(labels[key])
        assert len(layers["buttons"]) > len(state["buttons"])
        cli.call("click", x=5, y=layers["guiHeight"] / 2)
        wait(lambda s: len(s["buttons"]) == len(state["buttons"]), "close layers", 5)
        cli.call("scroll", amount=-1)
        time.sleep(.75)
    # A stopped train at a terminus may be outside the initial map window.
    for _ in range(5):
        if cli.call()["renderedCars"]:
            break
        cli.call("scroll", amount=-1)
        time.sleep(.6)
    before = cli.capture(host + "-before")
    assert not before["paused"]
    selected = select_station()
    click_button(selected["labels"]["expand"])
    cli.call("move", x=5, y=before["guiHeight"] / 2)
    first = wait(lambda s: (s.get("board") or {}).get("status") in ("READY", "LIMITED"),
                 "station board", 15)
    start = first["board"]["serverNow"]
    wait(lambda s: s["board"]["serverNow"] >= start + 1500 and s["board"]["arrivals"] and s["renderedCars"],
         "arrival refresh", 12)
    end = cli.capture(host + "-board")
    assert end["screen"].endswith(screen) and not end["paused"]
    assert end["selected"] == selected["selected"] and end["renderedCars"]
    assert end["labels"]["collapse"] in [b["label"] for b in end["buttons"]]
    click_button("×")
    wait(lambda s: not s.get("selected"), "dismiss board", 5)
    cli.call("resume")
    return {"host": host, "station": end["selected"], "cars": len(end["renderedCars"]),
            "arrivals": len(end["board"]["arrivals"]), "elapsedMs": end["board"]["serverNow"] - start}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("hosts", nargs="+", choices=HOSTS)
    parser.add_argument("--output", type=Path, default=cli.OUTPUT)
    args = parser.parse_args()
    cli.OUTPUT = args.output
    wait(lambda s: s["connected"] and (s.get("catalog") or {}).get("status") == "READY", "MTR world", 30)
    for host in args.hosts:
        try:
            print(json.dumps(check_host(host)), flush=True)
        except Exception:
            cli.capture(host + "-failure")
            raise


if __name__ == "__main__":
    main()
