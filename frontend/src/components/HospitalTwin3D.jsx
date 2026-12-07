import React, { useEffect, useRef, useState } from 'react';
import * as THREE from 'three';
import { OrbitControls } from 'three/examples/jsm/controls/OrbitControls.js';
import { Camera, Compass, Lock, RotateCcw, ShieldAlert } from 'lucide-react';

const STATUS_COLORS = {
  NORMAL: { hex: 0x10b981, emissive: 0x064e3b, css: '#10b981' },
  ALERT: { hex: 0xf59e0b, emissive: 0x78350f, css: '#f59e0b' },
  CRITICAL: { hex: 0xef4444, emissive: 0x7f1d1d, css: '#ef4444' },
};

export default function HospitalTwin3D({
  rooms = [],
  selectedRoomId,
  onSelectRoom,
  pulseRoomId,
}) {
  const containerRef = useRef(null);
  const sceneDataRef = useRef(null);
  const [labels, setLabels] = useState([]);
  const [autoRotate, setAutoRotate] = useState(false);
  const onSelectRef = useRef(onSelectRoom);
  onSelectRef.current = onSelectRoom;

  // Initialize Three.js scene once
  useEffect(() => {
    const container = containerRef.current;
    if (!container) return;

    const width = container.clientWidth || 720;
    const height = container.clientHeight || 480;

    const scene = new THREE.Scene();
    scene.background = new THREE.Color(0x060b14);
    scene.fog = new THREE.FogExp2(0x060b14, 0.022);

    const camera = new THREE.PerspectiveCamera(44, width / height, 0.1, 120);
    camera.position.set(0, 12.5, 13.5);

    const renderer = new THREE.WebGLRenderer({ antialias: true, powerPreference: 'high-performance' });
    renderer.setSize(width, height);
    renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, 2));
    renderer.shadowMap.enabled = true;
    renderer.shadowMap.type = THREE.PCFSoftShadowMap;
    container.innerHTML = '';
    container.appendChild(renderer.domElement);

    const controls = new OrbitControls(camera, renderer.domElement);
    controls.enableDamping = true;
    controls.dampingFactor = 0.06;
    controls.maxPolarAngle = Math.PI / 2.15;
    controls.minDistance = 5;
    controls.maxDistance = 28;
    controls.target.set(0, 0.5, -0.3);

    // Lighting
    const ambient = new THREE.AmbientLight(0xcbd5e1, 0.72);
    scene.add(ambient);

    const keyLight = new THREE.DirectionalLight(0xe0f2fe, 1.3);
    keyLight.position.set(8, 16, 10);
    keyLight.castShadow = true;
    keyLight.shadow.mapSize.set(1024, 1024);
    scene.add(keyLight);

    const fillLight = new THREE.DirectionalLight(0x38bdf8, 0.45);
    fillLight.position.set(-10, 8, -8);
    scene.add(fillLight);

    // Hospital Floor Base & Grid
    const baseGeom = new THREE.BoxGeometry(15.2, 0.28, 10.6);
    const baseMat = new THREE.MeshStandardMaterial({
      color: 0x0b1322,
      roughness: 0.75,
      metalness: 0.2,
    });
    const baseMesh = new THREE.Mesh(baseGeom, baseMat);
    baseMesh.position.set(0, -0.14, -0.3);
    baseMesh.receiveShadow = true;
    scene.add(baseMesh);

    const grid = new THREE.GridHelper(22, 22, 0x1e3a5f, 0x0f1f38);
    grid.position.y = 0.005;
    scene.add(grid);

    const roomGroup = new THREE.Group();
    scene.add(roomGroup);

    const raycaster = new THREE.Raycaster();
    const pointer = new THREE.Vector2();
    let pointerDownPos = { x: 0, y: 0 };

    const handlePointerDown = (event) => {
      pointerDownPos = { x: event.clientX, y: event.clientY };
    };

    const handlePointerUp = (event) => {
      const dx = event.clientX - pointerDownPos.x;
      const dy = event.clientY - pointerDownPos.y;
      if (Math.hypot(dx, dy) > 6) return;

      const rect = renderer.domElement.getBoundingClientRect();
      pointer.x = ((event.clientX - rect.left) / rect.width) * 2 - 1;
      pointer.y = -((event.clientY - rect.top) / rect.height) * 2 + 1;

      raycaster.setFromCamera(pointer, camera);
      const hits = raycaster.intersectObjects(roomGroup.children, true);
      for (const hit of hits) {
        let obj = hit.object;
        while (obj && !obj.userData?.roomId) {
          obj = obj.parent;
        }
        if (obj?.userData?.roomId) {
          onSelectRef.current?.(obj.userData.roomId);
          break;
        }
      }
    };

    renderer.domElement.addEventListener('pointerdown', handlePointerDown);
    renderer.domElement.addEventListener('pointerup', handlePointerUp);

    const resizeObserver = new ResizeObserver(() => {
      if (!container) return;
      const w = container.clientWidth || 720;
      const h = container.clientHeight || 480;
      camera.aspect = w / h;
      camera.updateProjectionMatrix();
      renderer.setSize(w, h);
    });
    resizeObserver.observe(container);

    const roomVisuals = new Map();
    sceneDataRef.current = {
      scene,
      camera,
      renderer,
      controls,
      roomGroup,
      roomVisuals,
      roomsSnapshot: [],
      selectedRoomId: null,
      pulseRoomId: null,
      autoRotate: false,
    };

    let animId = 0;
    const clock = new THREE.Clock();
    const projVec = new THREE.Vector3();
    let lastLabelsKey = '';

    const animate = () => {
      animId = requestAnimationFrame(animate);
      const elapsed = clock.getElapsedTime();
      const state = sceneDataRef.current;

      controls.autoRotate = Boolean(state?.autoRotate);
      controls.autoRotateSpeed = 0.85;
      controls.update();

      if (state) {
        state.roomVisuals.forEach((vis, id) => {
          const isSelected = state.selectedRoomId === id;
          const isPulsing = state.pulseRoomId === id;
          const status = vis.securityStatus;

          if (status === 'CRITICAL') {
            const pulse = 0.45 + 0.55 * Math.abs(Math.sin(elapsed * 4.5));
            vis.floorMat.opacity = 0.38 + pulse * 0.28;
            vis.beacon.scale.setScalar(1 + pulse * 0.45);
          } else if (status === 'ALERT') {
            const pulse = 0.4 + 0.45 * Math.abs(Math.sin(elapsed * 2.6));
            vis.floorMat.opacity = 0.3 + pulse * 0.2;
            vis.beacon.scale.setScalar(1 + pulse * 0.25);
          } else if (isPulsing) {
            const pulse = 0.5 + 0.5 * Math.sin(elapsed * 6);
            vis.floorMat.opacity = 0.35 + pulse * 0.25;
            vis.beacon.scale.setScalar(1.25);
          } else {
            vis.floorMat.opacity = isSelected ? 0.38 : 0.22;
            vis.beacon.scale.setScalar(1);
          }

          vis.selectionRing.visible = isSelected;
          if (isSelected) {
            vis.selectionRing.material.opacity = 0.65 + 0.35 * Math.sin(elapsed * 3.5);
          }
          vis.beacon.position.y = 2.45 + Math.sin(elapsed * 2.2 + id) * 0.08;
        });

        // Update projected HTML badge coordinates only when values change
        const cw = container.clientWidth || 720;
        const ch = container.clientHeight || 480;
        const nextLabels = [];
        let labelsKey = '';
        for (const room of state.roomsSnapshot) {
          projVec.set(room.layoutX, 2.75, room.layoutZ);
          projVec.project(camera);
          if (projVec.z < 1) {
            const x = Math.round((projVec.x * 0.5 + 0.5) * cw);
            const y = Math.round((-projVec.y * 0.5 + 0.5) * ch);
            labelsKey += `${room.id}:${x},${y},${room.securityStatus},${room.openIncidents}|`;
            nextLabels.push({
              id: room.id,
              code: room.code,
              name: room.name,
              securityStatus: room.securityStatus,
              restricted: room.restricted,
              openIncidents: room.openIncidents,
              x,
              y,
            });
          }
        }
        if (labelsKey !== lastLabelsKey) {
          lastLabelsKey = labelsKey;
          setLabels(nextLabels);
        }
      }

      renderer.render(scene, camera);
    };

    animate();

    return () => {
      cancelAnimationFrame(animId);
      resizeObserver.disconnect();
      renderer.domElement.removeEventListener('pointerdown', handlePointerDown);
      renderer.domElement.removeEventListener('pointerup', handlePointerUp);
      controls.dispose();
      renderer.dispose();
    };
  }, []);

  // Sync rooms into Three.js meshes whenever rooms array changes
  useEffect(() => {
    const state = sceneDataRef.current;
    if (!state) return;

    const { roomGroup, roomVisuals } = state;
    state.roomsSnapshot = rooms;

    // Clear existing meshes and dispose WebGL resources cleanly
    while (roomGroup.children.length > 0) {
      const child = roomGroup.children[0];
      child.traverse((obj) => {
        if (obj.geometry) obj.geometry.dispose();
        if (obj.material) {
          if (Array.isArray(obj.material)) {
            obj.material.forEach((m) => m.dispose());
          } else {
            obj.material.dispose();
          }
        }
      });
      roomGroup.remove(child);
    }
    roomVisuals.clear();

    const wallHeight = 2.05;

    for (const room of rooms) {
      const palette = STATUS_COLORS[room.securityStatus] || STATUS_COLORS.NORMAL;
      const group = new THREE.Group();
      group.position.set(room.layoutX, 0, room.layoutZ);
      group.userData = { roomId: room.id };

      // Interactive floor pad
      const floorGeom = new THREE.PlaneGeometry(room.layoutWidth - 0.14, room.layoutDepth - 0.14);
      const floorMat = new THREE.MeshStandardMaterial({
        color: palette.hex,
        emissive: palette.emissive,
        emissiveIntensity: 0.75,
        transparent: true,
        opacity: 0.24,
        side: THREE.DoubleSide,
      });
      const floorMesh = new THREE.Mesh(floorGeom, floorMat);
      floorMesh.rotation.x = -Math.PI / 2;
      floorMesh.position.y = 0.025;
      group.add(floorMesh);

      // Translucent room volume
      const boxGeom = new THREE.BoxGeometry(room.layoutWidth, wallHeight, room.layoutDepth);
      const boxMat = new THREE.MeshPhysicalMaterial({
        color: palette.hex,
        transparent: true,
        opacity: 0.08,
        roughness: 0.25,
        metalness: 0.05,
        depthWrite: false,
      });
      const boxMesh = new THREE.Mesh(boxGeom, boxMat);
      boxMesh.position.y = wallHeight / 2;
      group.add(boxMesh);

      // Wireframe architectural outline
      const edgesGeom = new THREE.EdgesGeometry(boxGeom);
      const edgesMat = new THREE.LineBasicMaterial({
        color: palette.hex,
        transparent: true,
        opacity: 0.85,
      });
      const wireframe = new THREE.LineSegments(edgesGeom, edgesMat);
      wireframe.position.y = wallHeight / 2;
      group.add(wireframe);

      // Selection floor highlight ring
      const ringGeom = new THREE.RingGeometry(
        Math.max(room.layoutWidth, room.layoutDepth) * 0.44,
        Math.max(room.layoutWidth, room.layoutDepth) * 0.5,
        36
      );
      const ringMat = new THREE.MeshBasicMaterial({
        color: 0x38bdf8,
        side: THREE.DoubleSide,
        transparent: true,
        opacity: 0.9,
      });
      const selectionRing = new THREE.Mesh(ringGeom, ringMat);
      selectionRing.rotation.x = -Math.PI / 2;
      selectionRing.position.y = 0.035;
      selectionRing.visible = selectedRoomId === room.id;
      group.add(selectionRing);

      // Minimalist clinical props inside room
      const propMat = new THREE.MeshStandardMaterial({
        color: 0x334155,
        roughness: 0.5,
        metalness: 0.35,
      });
      if (room.roomType === 'ICU' || room.roomType === 'GENERAL_WARD' || room.roomType === 'EMERGENCY') {
        const bed = new THREE.Mesh(new THREE.BoxGeometry(1.15, 0.32, 0.65), propMat);
        bed.position.set(-0.45, 0.18, 0);
        group.add(bed);
        const monitor = new THREE.Mesh(
          new THREE.BoxGeometry(0.18, 0.35, 0.24),
          new THREE.MeshStandardMaterial({ color: 0x0ea5e9, emissive: 0x0284c7, emissiveIntensity: 0.7 })
        );
        monitor.position.set(0.45, 0.55, -0.45);
        group.add(monitor);
      } else if (room.roomType === 'PHARMACY') {
        const shelf = new THREE.Mesh(new THREE.BoxGeometry(1.6, 1.1, 0.36), propMat);
        shelf.position.set(0, 0.55, -room.layoutDepth * 0.25);
        group.add(shelf);
      } else if (room.roomType === 'RECEPTION') {
        const desk = new THREE.Mesh(new THREE.BoxGeometry(1.7, 0.58, 0.5), propMat);
        desk.position.set(0, 0.29, 0.15);
        group.add(desk);
      }

      // Corner CCTV dome + translucent FOV cone
      const camDome = new THREE.Mesh(
        new THREE.SphereGeometry(0.12, 12, 12),
        new THREE.MeshStandardMaterial({ color: 0x38bdf8, emissive: 0x0284c7, emissiveIntensity: 0.6 })
      );
      camDome.position.set(room.layoutWidth * 0.38, wallHeight - 0.12, -room.layoutDepth * 0.38);
      group.add(camDome);

      const fovCone = new THREE.Mesh(
        new THREE.ConeGeometry(0.65, 1.4, 16, 1, true),
        new THREE.MeshBasicMaterial({
          color: 0x38bdf8,
          transparent: true,
          opacity: 0.08,
          side: THREE.DoubleSide,
          depthWrite: false,
        })
      );
      fovCone.position.set(room.layoutWidth * 0.24, wallHeight - 0.8, -room.layoutDepth * 0.24);
      fovCone.rotation.z = Math.PI * 0.16;
      fovCone.rotation.x = -Math.PI * 0.16;
      group.add(fovCone);

      // Overhead security beacon
      const beacon = new THREE.Mesh(
        new THREE.SphereGeometry(0.16, 16, 16),
        new THREE.MeshStandardMaterial({
          color: palette.hex,
          emissive: palette.hex,
          emissiveIntensity: room.securityStatus === 'NORMAL' ? 0.5 : 1.1,
        })
      );
      beacon.position.set(0, 2.45, 0);
      group.add(beacon);

      roomGroup.add(group);
      roomVisuals.set(room.id, {
        floorMat,
        beacon,
        selectionRing,
        securityStatus: room.securityStatus,
      });
    }
  }, [rooms]);

  // Update selection/pulse/autoRotate refs
  useEffect(() => {
    if (sceneDataRef.current) {
      sceneDataRef.current.selectedRoomId = selectedRoomId;
      sceneDataRef.current.pulseRoomId = pulseRoomId;
      sceneDataRef.current.autoRotate = autoRotate;
    }
  }, [selectedRoomId, pulseRoomId, autoRotate]);

  const focusRoom = (room) => {
    const state = sceneDataRef.current;
    if (!state || !room) return;
    state.controls.target.set(room.layoutX, 0.5, room.layoutZ);
    state.camera.position.set(room.layoutX + 3.2, 6.8, room.layoutZ + 5.2);
    onSelectRoom?.(room.id);
  };

  const resetCamera = () => {
    const state = sceneDataRef.current;
    if (!state) return;
    state.controls.target.set(0, 0.5, -0.3);
    state.camera.position.set(0, 12.5, 13.5);
  };

  return (
    <div style={{ position: 'relative', width: '100%', height: '500px', borderRadius: '14px', overflow: 'hidden', border: '1px solid var(--border)' }}>
      <div ref={containerRef} style={{ width: '100%', height: '100%' }} />

      {/* Projected 3D Room Labels */}
      <div style={{ position: 'absolute', inset: 0, pointerEvents: 'none', overflow: 'hidden' }}>
        {labels.map((label) => {
          const isSelected = label.id === selectedRoomId;
          const color = STATUS_COLORS[label.securityStatus]?.css || '#10b981';
          return (
            <button
              key={label.id}
              type="button"
              onClick={() => onSelectRoom?.(label.id)}
              style={{
                position: 'absolute',
                left: `${label.x}px`,
                top: `${label.y}px`,
                transform: 'translate(-50%, -100%)',
                pointerEvents: 'auto',
                display: 'inline-flex',
                alignItems: 'center',
                gap: '6px',
                padding: '4px 9px',
                borderRadius: '999px',
                border: `1px solid ${isSelected ? '#38bdf8' : color}`,
                background: isSelected ? 'rgba(14, 165, 233, 0.28)' : 'rgba(7, 13, 23, 0.84)',
                color: '#f8fafc',
                fontSize: '0.72rem',
                fontWeight: 600,
                cursor: 'pointer',
                backdropFilter: 'blur(6px)',
                boxShadow: '0 4px 14px rgba(0,0,0,0.45)',
                whiteSpace: 'nowrap',
              }}
            >
              <span
                className={label.securityStatus !== 'NORMAL' ? 'pulse-dot' : ''}
                style={{
                  width: 7,
                  height: 7,
                  borderRadius: '999px',
                  background: color,
                }}
              />
              <span>{label.name}</span>
              {label.restricted && <Lock size={11} color="#94a3b8" />}
              {label.openIncidents > 0 && (
                <span
                  style={{
                    background: 'rgba(239, 68, 68, 0.9)',
                    color: '#fff',
                    borderRadius: '999px',
                    padding: '0 5px',
                    fontSize: '0.66rem',
                  }}
                >
                  {label.openIncidents}
                </span>
              )}
            </button>
          );
        })}
      </div>

      {/* Top-Left Twin HUD */}
      <div
        style={{
          position: 'absolute',
          top: 12,
          left: 12,
          display: 'flex',
          alignItems: 'center',
          gap: 8,
          padding: '6px 11px',
          borderRadius: 10,
          background: 'rgba(7, 13, 23, 0.82)',
          border: '1px solid var(--border)',
          backdropFilter: 'blur(8px)',
          fontSize: '0.75rem',
        }}
      >
        <Compass size={14} color="#38bdf8" />
        <span style={{ fontWeight: 600 }}>3D Clinical Twin · Level 1</span>
        <span style={{ color: 'var(--text-muted)' }}>| Click room or drag to orbit</span>
      </div>

      {/* Top-Right Camera Controls */}
      <div style={{ position: 'absolute', top: 12, right: 12, display: 'flex', gap: 8 }}>
        <button
          type="button"
          className="btn"
          style={{ padding: '6px 10px', fontSize: '0.75rem', background: 'rgba(7, 13, 23, 0.85)' }}
          onClick={() => setAutoRotate((prev) => !prev)}
        >
          <Camera size={13} />
          {autoRotate ? 'Stop Orbit' : 'Auto Orbit'}
        </button>
        <button
          type="button"
          className="btn"
          style={{ padding: '6px 10px', fontSize: '0.75rem', background: 'rgba(7, 13, 23, 0.85)' }}
          onClick={resetCamera}
        >
          <RotateCcw size={13} />
          Overview
        </button>
      </div>

      {/* Bottom Legend + Quick Jump */}
      <div
        style={{
          position: 'absolute',
          bottom: 12,
          left: 12,
          right: 12,
          display: 'flex',
          flexWrap: 'wrap',
          alignItems: 'center',
          justifyContent: 'space-between',
          gap: 8,
          pointerEvents: 'none',
        }}
      >
        <div
          style={{
            display: 'flex',
            gap: 12,
            padding: '6px 12px',
            borderRadius: 10,
            background: 'rgba(7, 13, 23, 0.84)',
            border: '1px solid var(--border)',
            fontSize: '0.72rem',
            pointerEvents: 'auto',
          }}
        >
          <span style={{ display: 'inline-flex', alignItems: 'center', gap: 5 }}>
            <span style={{ width: 8, height: 8, borderRadius: 99, background: '#10b981' }} /> Normal
          </span>
          <span style={{ display: 'inline-flex', alignItems: 'center', gap: 5 }}>
            <span style={{ width: 8, height: 8, borderRadius: 99, background: '#f59e0b' }} /> Alert
          </span>
          <span style={{ display: 'inline-flex', alignItems: 'center', gap: 5 }}>
            <span style={{ width: 8, height: 8, borderRadius: 99, background: '#ef4444' }} /> Critical
          </span>
        </div>

        <div style={{ display: 'flex', flexWrap: 'wrap', gap: 6, pointerEvents: 'auto' }}>
          {rooms.map((room) => (
            <button
              key={room.id}
              type="button"
              onClick={() => focusRoom(room)}
              style={{
                padding: '4px 9px',
                borderRadius: 8,
                fontSize: '0.72rem',
                fontWeight: 500,
                cursor: 'pointer',
                border: `1px solid ${selectedRoomId === room.id ? '#38bdf8' : 'var(--border)'}`,
                background: selectedRoomId === room.id ? 'rgba(14, 165, 233, 0.25)' : 'rgba(7, 13, 23, 0.84)',
                color: '#e2e8f0',
                display: 'inline-flex',
                alignItems: 'center',
                gap: 4,
              }}
            >
              {room.securityStatus !== 'NORMAL' && <ShieldAlert size={11} color={STATUS_COLORS[room.securityStatus]?.css} />}
              {room.name}
            </button>
          ))}
        </div>
      </div>
    </div>
  );
}
