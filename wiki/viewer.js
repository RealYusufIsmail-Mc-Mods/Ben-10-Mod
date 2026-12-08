/*
 * Interactive 3D alien viewer for the wiki.
 *
 * Reads the mod's own assets (Bedrock geo, texture, glow mask, GeckoLib animation JSON) and draws them with three.js.
 * Conventions follow tools/alien-gen so the result matches the WebP clips:
 *   - geo x is negated (Bedrock mirrors X), so the model is built in "engine" coordinates: x = -geo x.
 *   - bone pose is applied about the bone pivot as rotation Z*Y*X of (-rx, ry, -rz), position (-px, py, pz).
 *   - per-face uv is {uv:[u,v], uv_size:[w,h]}: corner (a,b) of a face samples (u + a*w, v + b*h); negative sizes flip.
 *     Box uv ([u,v] with optional mirror) is supported too, but the shipped aliens only use per-face uv.
 *
 * three.js is loaded from cdnjs only when a viewer scrolls near, so pages without WebGL or without a scroll cost nothing.
 * On any failure the element keeps its poster and WebP tabs.
 */
(() => {
  "use strict";

  const THREE_URL = "https://cdnjs.cloudflare.com/ajax/libs/three.js/r128/three.min.js";
  const THREE_SHA384 = "sha384-CI3ELBVUz9XQO+97x6nwMDPosPR5XvsxW2ua7N1Xeygeh1IxtgqtCkGfQY9WWdHu";
  const reducedMotion = window.matchMedia("(prefers-reduced-motion: reduce)");
  const DEG = Math.PI / 180;

  // Face table copied from tools/alien-gen/engine.py FACES: normal, start corner, u axis, v axis, size axes.
  const FACES = {
    north: { n: [0, 0, -1], start: (lo, hi) => [hi[0], hi[1], lo[2]], u: [-1, 0, 0], v: [0, -1, 0], ui: 0, vi: 1 },
    south: { n: [0, 0, 1], start: (lo, hi) => [lo[0], hi[1], hi[2]], u: [1, 0, 0], v: [0, -1, 0], ui: 0, vi: 1 },
    east: { n: [1, 0, 0], start: (lo, hi) => [hi[0], hi[1], hi[2]], u: [0, 0, -1], v: [0, -1, 0], ui: 2, vi: 1 },
    west: { n: [-1, 0, 0], start: (lo, hi) => [lo[0], hi[1], lo[2]], u: [0, 0, 1], v: [0, -1, 0], ui: 2, vi: 1 },
    up: { n: [0, 1, 0], start: (lo, hi) => [lo[0], hi[1], lo[2]], u: [1, 0, 0], v: [0, 0, 1], ui: 0, vi: 2 },
    down: { n: [0, -1, 0], start: (lo, hi) => [lo[0], lo[1], hi[2]], u: [1, 0, 0], v: [0, 0, -1], ui: 0, vi: 2 },
  };

  let threePromise = null;
  function loadThree() {
    if (window.THREE) return Promise.resolve();
    if (!threePromise) {
      threePromise = new Promise((resolve, reject) => {
        const script = document.createElement("script");
        script.src = THREE_URL;
        script.integrity = THREE_SHA384;
        script.crossOrigin = "anonymous";
        script.onload = () => (window.THREE ? resolve() : reject(new Error("three.js did not load")));
        script.onerror = () => reject(new Error("three.js request failed"));
        document.head.appendChild(script);
      });
    }
    return threePromise;
  }

  function loadImage(url) {
    return new Promise((resolve, reject) => {
      const image = new Image();
      image.onload = () => resolve(image);
      image.onerror = () => reject(new Error(`could not load ${url}`));
      image.src = url;
    });
  }

  async function loadJson(url) {
    const response = await fetch(url);
    if (!response.ok) throw new Error(`${url}: ${response.status}`);
    return response.json();
  }

  // ------------------------------------------------------------------ geometry
  function boxUv(cube, mirror) {
    const [u, v] = cube.uv;
    const [w, h, d] = cube.size;
    const faces = {
      up: { uv: [u + d, v], uv_size: [w, d] },
      down: { uv: [u + d + w, v + d], uv_size: [w, -d] },
      east: { uv: [u, v + d], uv_size: [d, h] },
      north: { uv: [u + d, v + d], uv_size: [w, h] },
      west: { uv: [u + d + w, v + d], uv_size: [d, h] },
      south: { uv: [u + 2 * d + w, v + d], uv_size: [w, h] },
    };
    if (mirror) {
      for (const face of Object.values(faces)) {
        face.uv = [face.uv[0] + face.uv_size[0], face.uv[1]];
        face.uv_size = [-face.uv_size[0], face.uv_size[1]];
      }
      [faces.east, faces.west] = [faces.west, faces.east];
    }
    return faces;
  }

  /** One cube as a BufferGeometry in bone-local pixel coordinates (engine axes, origin at the bone pivot). */
  function cubeGeometry(cube, pivot, texW, texH, boneMirror) {
    const THREE = window.THREE;
    const inflate = cube.inflate || 0;
    const size = cube.size;
    const lo = [-(cube.origin[0] + size[0]) - inflate, cube.origin[1] - inflate, cube.origin[2] - inflate];
    const hi = [lo[0] + size[0] + 2 * inflate, lo[1] + size[1] + 2 * inflate, lo[2] + size[2] + 2 * inflate];
    const span = [hi[0] - lo[0], hi[1] - lo[1], hi[2] - lo[2]];
    const faces = Array.isArray(cube.uv) ? boxUv(cube, cube.mirror ?? boneMirror) : cube.uv || {};
    const positions = [];
    const normals = [];
    const uvs = [];
    const indices = [];
    for (const [name, spec] of Object.entries(FACES)) {
      const face = faces[name];
      if (!face || span[spec.ui] <= 0 || span[spec.vi] <= 0) continue;
      const start = spec.start(lo, hi);
      const U = spec.u.map((c) => c * span[spec.ui]);
      const V = spec.v.map((c) => c * span[spec.vi]);
      const base = positions.length / 3;
      const [u0, v0] = face.uv;
      const [du, dv] = face.uv_size;
      for (const [a, b] of [[0, 0], [1, 0], [0, 1], [1, 1]]) {
        for (let i = 0; i < 3; i++) positions.push(start[i] + U[i] * a + V[i] * b - pivot[i]);
        normals.push(...spec.n);
        uvs.push((u0 + a * du) / texW, 1 - (v0 + b * dv) / texH);
      }
      // keep triangles counter-clockwise as seen from outside, whatever the sign of the u/v axes
      const cross = [U[1] * V[2] - U[2] * V[1], U[2] * V[0] - U[0] * V[2], U[0] * V[1] - U[1] * V[0]];
      const facing = cross[0] * spec.n[0] + cross[1] * spec.n[1] + cross[2] * spec.n[2];
      if (facing > 0) indices.push(base, base + 1, base + 3, base, base + 3, base + 2);
      else indices.push(base, base + 3, base + 1, base, base + 2, base + 3);
    }
    if (!indices.length) return null;
    const geometry = new THREE.BufferGeometry();
    geometry.setAttribute("position", new THREE.Float32BufferAttribute(positions, 3));
    geometry.setAttribute("normal", new THREE.Float32BufferAttribute(normals, 3));
    geometry.setAttribute("uv", new THREE.Float32BufferAttribute(uvs, 2));
    geometry.setIndex(indices);
    return { geometry, flat: Math.min(span[0], span[1], span[2]) <= 0 };
  }

  function buildModel(geoJson, materials) {
    const THREE = window.THREE;
    const geo = geoJson["minecraft:geometry"][0];
    const texW = geo.description.texture_width || 64;
    const texH = geo.description.texture_height || 64;
    const root = new THREE.Group();
    root.scale.setScalar(1 / 16); // geo units are pixels, 16 to a block
    const bones = new Map();
    for (const bone of geo.bones) {
      const pivot = [-(bone.pivot?.[0] ?? 0), bone.pivot?.[1] ?? 0, bone.pivot?.[2] ?? 0];
      const group = new THREE.Group();
      group.name = bone.name;
      const rotation = bone.rotation || [0, 0, 0];
      bones.set(bone.name, {
        group,
        pivot,
        parent: bone.parent,
        rest: { x: 0, y: 0, z: 0 },
        baseRotation: [-rotation[0], rotation[1], -rotation[2]],
      });
      for (const cube of bone.cubes || []) {
        const built = cubeGeometry(cube, pivot, texW, texH, bone.mirror);
        if (!built) continue;
        const mesh = new THREE.Mesh(built.geometry, built.flat ? materials.double : materials.front);
        if (cube.rotation) {
          // cube-level rotation about the cube pivot; not used by shipped aliens but part of the format
          const cp = cube.pivot || [0, 0, 0];
          const wrapper = new THREE.Group();
          wrapper.position.set(-cp[0] - pivot[0], cp[1] - pivot[1], cp[2] - pivot[2]);
          wrapper.rotation.set(-cube.rotation[0] * DEG, cube.rotation[1] * DEG, -cube.rotation[2] * DEG, "ZYX");
          mesh.position.set(-wrapper.position.x, -wrapper.position.y, -wrapper.position.z);
          wrapper.add(mesh);
          group.add(wrapper);
        } else {
          group.add(mesh);
        }
      }
    }
    for (const [name, bone] of bones) {
      const parent = bone.parent && bones.get(bone.parent);
      if (parent) {
        bone.group.position.set(bone.pivot[0] - parent.pivot[0], bone.pivot[1] - parent.pivot[1], bone.pivot[2] - parent.pivot[2]);
        parent.group.add(bone.group);
      } else {
        bone.group.position.set(bone.pivot[0], bone.pivot[1], bone.pivot[2]);
        root.add(bone.group);
      }
      bone.rest = { x: bone.group.position.x, y: bone.group.position.y, z: bone.group.position.z };
      void name;
    }
    return { root, bones };
  }

  // ------------------------------------------------------------------ animation
  function parseVector(raw) {
    const num = (v) => (typeof v === "number" ? v : Number.parseFloat(v) || 0);
    if (Array.isArray(raw)) return { v: raw.map(num), mode: "linear" };
    if (typeof raw === "number") return { v: [raw, raw, raw], mode: "linear" };
    if (raw && typeof raw === "object") {
      const vec = raw.post ?? raw.vector ?? raw.pre ?? [0, 0, 0];
      return { v: vec.map(num), mode: raw.lerp_mode || "linear" };
    }
    return { v: [0, 0, 0], mode: "linear" };
  }

  function parseChannel(raw) {
    if (raw === undefined) return null;
    const isMap = raw && typeof raw === "object" && !Array.isArray(raw) && !("vector" in raw) && !("post" in raw);
    if (!isMap) return [{ t: 0, ...parseVector(raw) }];
    return Object.entries(raw)
      .map(([time, value]) => ({ t: Number.parseFloat(time), ...parseVector(value) }))
      .sort((a, b) => a.t - b.t);
  }

  function parseClips(animJson, id) {
    const clips = [];
    for (const [fullName, clip] of Object.entries(animJson.animations || {})) {
      const bones = {};
      let end = clip.animation_length || 0;
      for (const [boneName, channels] of Object.entries(clip.bones || {})) {
        bones[boneName] = {
          rotation: parseChannel(channels.rotation),
          position: parseChannel(channels.position),
          scale: parseChannel(channels.scale),
        };
        for (const list of Object.values(bones[boneName])) if (list) end = Math.max(end, list[list.length - 1].t);
      }
      const key = fullName.replace(`animation.${id}.`, "").replace(/^animation\./, "");
      clips.push({
        key,
        label: key.replace(/_/g, " ").replace(/^./, (c) => c.toUpperCase()),
        loop: clip.loop === true,
        length: clip.animation_length || end,
        bones,
      });
    }
    // idle and walk first, then the rest in file order
    const order = (clip) => ({ idle: 0, walk: 1 }[clip.key] ?? 2);
    return clips.sort((a, b) => order(a) - order(b));
  }

  function sampleChannel(keys, t, wrap) {
    const last = keys[keys.length - 1].t;
    if (wrap && last > 0) t %= last;
    if (keys.length === 1 || t <= keys[0].t) return keys[0].v;
    if (t >= last) return keys[keys.length - 1].v;
    let i = 0;
    while (i < keys.length - 2 && t > keys[i + 1].t) i++;
    const k0 = keys[i];
    const k1 = keys[i + 1];
    const k = k1.t > k0.t ? (t - k0.t) / (k1.t - k0.t) : 0;
    if (k0.mode === "catmullrom" || k1.mode === "catmullrom") {
      const p0 = keys[Math.max(i - 1, 0)].v;
      const p3 = keys[Math.min(i + 2, keys.length - 1)].v;
      return k0.v.map((p1, axis) => {
        const p2 = k1.v[axis];
        const a = p0[axis];
        const d = p3[axis];
        return 0.5 * (2 * p1 + (-a + p2) * k + (2 * a - 5 * p1 + 4 * p2 - d) * k * k + (-a + 3 * p1 - 3 * p2 + d) * k * k * k);
      });
    }
    return k0.v.map((a, axis) => a + (k1.v[axis] - a) * k);
  }

  function applyPose(model, clip, t) {
    for (const [name, bone] of model.bones) {
      const channels = clip && clip.bones[name];
      let rx = 0, ry = 0, rz = 0, px = 0, py = 0, pz = 0, sx = 1, sy = 1, sz = 1;
      if (channels) {
        if (channels.rotation) [rx, ry, rz] = sampleChannel(channels.rotation, t, clip.loop);
        if (channels.position) [px, py, pz] = sampleChannel(channels.position, t, clip.loop);
        if (channels.scale) [sx, sy, sz] = sampleChannel(channels.scale, t, clip.loop);
      }
      bone.group.rotation.set(
        (bone.baseRotation[0] - rx) * DEG,
        (bone.baseRotation[1] + ry) * DEG,
        (bone.baseRotation[2] - rz) * DEG,
        "ZYX"
      );
      bone.group.position.set(bone.rest.x - px, bone.rest.y + py, bone.rest.z + pz);
      bone.group.scale.set(sx, sy, sz);
    }
  }

  // ------------------------------------------------------------------ textures
  function makeTexture(THREE, source) {
    const texture = new THREE.Texture(source);
    texture.magFilter = THREE.NearestFilter;
    texture.minFilter = THREE.NearestFilter;
    texture.generateMipmaps = false;
    texture.needsUpdate = true;
    return texture;
  }

  /** Emission map: the texture shown at full brightness wherever the glow mask has alpha (as the mod's glow layer does). */
  function glowTexture(THREE, texImage, glowImage) {
    try {
      const w = texImage.width;
      const h = texImage.height;
      const read = (image) => {
        const canvas = document.createElement("canvas");
        canvas.width = w;
        canvas.height = h;
        const ctx = canvas.getContext("2d", { willReadFrequently: true });
        ctx.drawImage(image, 0, 0, w, h);
        return { canvas, ctx, data: ctx.getImageData(0, 0, w, h) };
      };
      const tex = read(texImage);
      const glow = read(glowImage);
      for (let i = 0; i < tex.data.data.length; i += 4) {
        const e = glow.data.data[i + 3] / 255;
        tex.data.data[i] *= e;
        tex.data.data[i + 1] *= e;
        tex.data.data[i + 2] *= e;
        tex.data.data[i + 3] = 255;
      }
      tex.ctx.putImageData(tex.data, 0, 0);
      return makeTexture(THREE, tex.canvas);
    } catch (error) {
      return null; // tainted canvas (file://) or unreadable: skip the glow layer
    }
  }

  // ------------------------------------------------------------------ the viewer
  async function createViewer(figure) {
    await loadThree();
    const THREE = window.THREE;
    const id = figure.dataset.alien;
    const stage = figure.querySelector(".clip-stage");
    const [geoJson, animJson, texImage, glowImage] = await Promise.all([
      loadJson(figure.dataset.geo),
      loadJson(figure.dataset.anim),
      loadImage(figure.dataset.texture),
      figure.dataset.glow ? loadImage(figure.dataset.glow).catch(() => null) : Promise.resolve(null),
    ]);

    const renderer = new THREE.WebGLRenderer({ antialias: true, alpha: true, powerPreference: "low-power" });
    renderer.setClearColor(0x000000, 0);

    const map = makeTexture(THREE, texImage);
    const emissiveMap = glowImage ? glowTexture(THREE, texImage, glowImage) : null;
    const options = { map, alphaTest: 0.5 };
    if (emissiveMap) Object.assign(options, { emissiveMap, emissive: 0xffffff });
    const materials = {
      front: new THREE.MeshLambertMaterial(options),
      double: new THREE.MeshLambertMaterial({ ...options, side: THREE.DoubleSide }),
    };

    const model = buildModel(geoJson, materials);
    const clips = parseClips(animJson, id);
    const scene = new THREE.Scene();
    scene.add(new THREE.AmbientLight(0xffffff, 0.55));
    const sun = new THREE.DirectionalLight(0xffffff, 0.7);
    sun.position.set(-0.45, 0.75, -0.55); // same light direction as the poster renderer
    scene.add(sun);
    scene.add(model.root);

    // soft contact shadow so the model does not float
    const box = new THREE.Box3().setFromObject(model.root);
    const sphere = box.getBoundingSphere(new THREE.Sphere());
    const footprint = Math.max(box.max.x - box.min.x, box.max.z - box.min.z);
    const shadowCanvas = document.createElement("canvas");
    shadowCanvas.width = shadowCanvas.height = 64;
    const sctx = shadowCanvas.getContext("2d");
    const grad = sctx.createRadialGradient(32, 32, 2, 32, 32, 32);
    grad.addColorStop(0, "rgba(0,0,0,0.55)");
    grad.addColorStop(1, "rgba(0,0,0,0)");
    sctx.fillStyle = grad;
    sctx.fillRect(0, 0, 64, 64);
    const shadow = new THREE.Mesh(
      new THREE.PlaneGeometry(footprint * 1.5, footprint * 1.5),
      new THREE.MeshBasicMaterial({ map: new THREE.CanvasTexture(shadowCanvas), transparent: true, depthWrite: false })
    );
    shadow.rotation.x = -Math.PI / 2;
    shadow.position.y = box.min.y + 0.002;
    scene.add(shadow);

    const camera = new THREE.PerspectiveCamera(30, 1, 0.05, 100);
    const target = sphere.center.clone();
    const fitDistance = (sphere.radius / Math.sin((camera.fov * DEG) / 2)) * 1.02;
    const start = { yaw: -28 * DEG, pitch: 12 * DEG, dist: fitDistance };
    const view = { ...start };
    let dirty = true;
    let spinning = false;
    let playing = !reducedMotion.matches;
    let clip = clips.find((c) => c.key === "idle") || clips[0] || null;
    let clock = 0;
    let holdUntil = 0;

    function placeCamera() {
      const cp = Math.cos(view.pitch);
      camera.position.set(
        target.x + view.dist * Math.sin(view.yaw) * cp,
        target.y + view.dist * Math.sin(view.pitch),
        target.z - view.dist * Math.cos(view.yaw) * cp
      );
      camera.lookAt(target);
    }

    // DOM: canvas inside the stage, controls under it
    const canvas = renderer.domElement;
    canvas.className = "viewer-canvas";
    canvas.tabIndex = 0;
    canvas.setAttribute("role", "img");
    canvas.setAttribute("aria-label", `Interactive 3D model of ${figure.dataset.name}. Drag to rotate, scroll to zoom, double-click to reset.`);
    stage.appendChild(canvas);

    const controls = document.createElement("div");
    controls.className = "viewer-controls";
    controls.setAttribute("role", "group");
    controls.setAttribute("aria-label", `Animations for ${figure.dataset.name}`);
    const playButton = document.createElement("button");
    playButton.type = "button";
    playButton.className = "viewer-play";
    controls.appendChild(playButton);
    const clipButtons = new Map();
    // A few primary clips get buttons; everything else (punches, transform, guard...) goes in a "More clips" menu.
    const SPECIALS = ["roll", "fly", "run", "float", "haymaker", "clap"];
    const wanted = figure.dataset.primary
      ? figure.dataset.primary.split(",")
      : ["idle", "walk", ...SPECIALS, "attack"];
    const primary = wanted.map((key) => clips.find((c) => c.key === key)).filter(Boolean).slice(0, 5);
    const more = clips.filter((c) => !primary.includes(c));
    for (const c of primary) {
      const button = document.createElement("button");
      button.type = "button";
      button.className = "clip-tab";
      button.textContent = c.label;
      button.addEventListener("click", () => selectClip(c, true));
      clipButtons.set(c, button);
      controls.appendChild(button);
    }
    let moreSelect = null;
    if (more.length) {
      moreSelect = document.createElement("select");
      moreSelect.className = "clip-more";
      moreSelect.setAttribute("aria-label", "More clips");
      moreSelect.add(new Option("More clips", ""));
      for (const c of more) moreSelect.add(new Option(c.label, c.key));
      moreSelect.addEventListener("change", () => {
        const picked = more.find((c) => c.key === moreSelect.value);
        if (picked) selectClip(picked, true);
      });
      controls.appendChild(moreSelect);
    }
    const spinButton = document.createElement("button");
    spinButton.type = "button";
    spinButton.className = "clip-tab viewer-spin";
    spinButton.textContent = "Spin";
    spinButton.setAttribute("aria-pressed", "false");
    spinButton.addEventListener("click", () => {
      spinning = !spinning;
      spinButton.setAttribute("aria-pressed", String(spinning));
      dirty = true;
    });
    controls.appendChild(spinButton);
    figure.querySelector(".clip-tabs")?.after(controls);

    function syncButtons() {
      for (const [c, button] of clipButtons) button.setAttribute("aria-pressed", String(c === clip));
      if (moreSelect) {
        const inMenu = more.includes(clip);
        moreSelect.value = inMenu ? clip.key : "";
        moreSelect.classList.toggle("is-active", inMenu);
      }
      playButton.textContent = playing ? "Pause" : "Play";
      playButton.setAttribute("aria-label", playing ? "Pause animation" : "Play animation");
    }
    function selectClip(next, start) {
      clip = next;
      clock = 0;
      holdUntil = 0;
      if (start) playing = true;
      applyPose(model, clip, 0);
      syncButtons();
      dirty = true;
    }
    playButton.addEventListener("click", () => {
      playing = !playing;
      syncButtons();
      dirty = true;
    });

    // orbit, zoom, reset
    const pointers = new Map();
    let pinch = 0;
    const minDist = fitDistance * 0.45;
    const maxDist = fitDistance * 2.2;
    const clampView = () => {
      view.pitch = Math.max(-0.1, Math.min(1.4, view.pitch));
      view.dist = Math.max(minDist, Math.min(maxDist, view.dist));
      dirty = true;
    };
    canvas.addEventListener("pointerdown", (event) => {
      canvas.setPointerCapture(event.pointerId);
      pointers.set(event.pointerId, { x: event.clientX, y: event.clientY });
      pinch = pointers.size === 2 ? pointerGap() : 0;
      figure.classList.add("is-dragging");
    });
    canvas.addEventListener("pointermove", (event) => {
      const previous = pointers.get(event.pointerId);
      if (!previous) return;
      const dx = event.clientX - previous.x;
      const dy = event.clientY - previous.y;
      pointers.set(event.pointerId, { x: event.clientX, y: event.clientY });
      if (pointers.size === 2) {
        const gap = pointerGap();
        if (pinch > 0) view.dist *= pinch / gap;
        pinch = gap;
      } else {
        view.yaw -= dx * 0.009;
        view.pitch += dy * 0.006;
      }
      clampView();
    });
    const release = (event) => {
      pointers.delete(event.pointerId);
      pinch = 0;
      if (!pointers.size) figure.classList.remove("is-dragging");
    };
    canvas.addEventListener("pointerup", release);
    canvas.addEventListener("pointercancel", release);
    function pointerGap() {
      const [a, b] = [...pointers.values()];
      return Math.hypot(a.x - b.x, a.y - b.y) || 1;
    }
    canvas.addEventListener("wheel", (event) => {
      event.preventDefault();
      view.dist *= Math.exp(event.deltaY * 0.0012);
      clampView();
    }, { passive: false });
    const reset = () => {
      Object.assign(view, start);
      dirty = true;
    };
    canvas.addEventListener("dblclick", reset);
    canvas.addEventListener("keydown", (event) => {
      const moves = { ArrowLeft: () => (view.yaw -= 0.12), ArrowRight: () => (view.yaw += 0.12), ArrowUp: () => (view.pitch += 0.08), ArrowDown: () => (view.pitch -= 0.08), "+": () => (view.dist *= 0.9), "=": () => (view.dist *= 0.9), "-": () => (view.dist /= 0.9), Home: reset };
      if (moves[event.key]) {
        event.preventDefault();
        moves[event.key]();
        clampView();
      }
    });
    canvas.addEventListener("webglcontextlost", (event) => {
      event.preventDefault();
      teardown();
    });

    function resize() {
      const { clientWidth: w, clientHeight: h } = stage;
      if (!w || !h) return;
      renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, 2));
      renderer.setSize(w, h, false);
      camera.aspect = w / h;
      // keep the whole model in frame on portrait stages by backing off
      camera.fov = camera.aspect < 1 ? (2 * Math.atan(Math.tan(15 * DEG) / camera.aspect)) / DEG : 30;
      camera.updateProjectionMatrix();
      dirty = true;
    }
    const resizeObserver = new ResizeObserver(resize);
    resizeObserver.observe(stage);

    let visible = true;
    const visibility = new IntersectionObserver((entries) => {
      visible = entries[entries.length - 1].isIntersecting;
    });
    visibility.observe(figure);

    let last = performance.now();
    let frame = 0;
    function tick(now) {
      frame = requestAnimationFrame(tick);
      const dt = Math.min((now - last) / 1000, 0.1);
      last = now;
      if (!visible || document.hidden) return;
      if (playing && clip) {
        clock += dt;
        let t = clock;
        if (!clip.loop && clip.length > 0) {
          // play once, hold the end pose briefly, then replay
          if (clock > clip.length) {
            holdUntil = holdUntil || now + 700;
            t = clip.length;
            if (now > holdUntil) {
              clock = 0;
              holdUntil = 0;
              t = 0;
            }
          }
        }
        applyPose(model, clip, t);
        dirty = true;
      }
      if (spinning) {
        view.yaw += dt * 0.7;
        dirty = true;
      }
      if (dirty) {
        placeCamera();
        renderer.render(scene, camera);
        dirty = false;
      }
    }

    function teardown() {
      cancelAnimationFrame(frame);
      resizeObserver.disconnect();
      visibility.disconnect();
      canvas.remove();
      controls.remove();
      figure.classList.remove("is-3d");
      renderer.dispose();
    }

    applyPose(model, clip, 0);
    syncButtons();
    stage.appendChild(canvas);
    resize();
    figure.classList.add("is-3d");
    figure.dataset.viewerState = "ready";
    frame = requestAnimationFrame(tick);
    // exposed for tests and debugging
    figure.viewer = { view, get playing() { return playing; }, get clip() { return clip && clip.key; }, selectClip: (key) => selectClip(clips.find((c) => c.key === key) || clip, true) };
  }

  function hasWebGL() {
    try {
      const canvas = document.createElement("canvas");
      return Boolean(canvas.getContext("webgl2") || canvas.getContext("webgl"));
    } catch (error) {
      return false;
    }
  }

  function boot() {
    const figures = [...document.querySelectorAll("[data-alien-viewer]")];
    if (!figures.length || !hasWebGL() || !("IntersectionObserver" in window)) return;
    const observer = new IntersectionObserver((entries) => {
      for (const entry of entries) {
        if (!entry.isIntersecting) continue;
        observer.unobserve(entry.target);
        createViewer(entry.target).catch((error) => {
          entry.target.dataset.viewerState = "failed";
          console.warn("3D viewer unavailable, showing the pre-rendered clips instead:", error.message);
        });
      }
    }, { rootMargin: "300px" });
    for (const figure of figures) observer.observe(figure);
  }

  if (document.readyState === "loading") document.addEventListener("DOMContentLoaded", boot);
  else boot();
})();
