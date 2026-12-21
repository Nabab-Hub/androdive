"use client";

import React, { useState } from "react";
import { motion } from "framer-motion";
import {
  Activity,
  ArrowUpRight,
  Cpu,
  Download,
  Github,
  KeyRound,
  Layers,
  Mic,
  MonitorSmartphone,
  MousePointerClick,
  Pause,
  ShieldCheck,
  Terminal,
  X,
} from "lucide-react";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { BentoGrid, BentoGridItem } from "@/components/ui/bento-grid";
import { GridBackground } from "@/components/ui/background-beams";
import { MovingBorderButton } from "@/components/ui/moving-border";
import { Spotlight } from "@/components/ui/spotlight";

const BASE_PATH = process.env.NODE_ENV === "production" ? "/androdive" : "";

const TABS = [
  { id: "session", label: "Live Session" },
  { id: "rotation", label: "Key Rotation" },
  { id: "tools", label: "Tool Calls" },
] as const;

type TabId = (typeof TABS)[number]["id"];

export default function HomePage() {
  const [activeTab, setActiveTab] = useState<TabId>("session");

  return (
    <div className="min-h-screen bg-zinc-950 text-zinc-100">
      {/* Floating Navbar */}
      <header className="sticky top-0 z-50 border-b border-zinc-800/70 bg-zinc-950/75 backdrop-blur-xl">
        <div className="mx-auto flex h-16 max-w-6xl items-center justify-between px-6">
          <a href="#" className="flex items-center gap-2.5">
            <img
              src={`${BASE_PATH}/logo.png`}
              alt="Androdive"
              className="h-8 w-8 object-contain"
            />
            <span className="text-sm font-semibold tracking-tight text-zinc-100">
              Androdive
            </span>
          </a>

          <nav className="hidden items-center gap-7 text-xs font-medium text-zinc-400 md:flex">
            <a href="#capabilities" className="transition hover:text-zinc-100">
              Capabilities
            </a>
            <a href="#setup" className="transition hover:text-zinc-100">
              Quick Start
            </a>
            <a
              href="https://github.com/Nabab-Hub/androdive/blob/main/docs/ARCHITECTURE.md"
              className="transition hover:text-zinc-100"
            >
              Architecture
            </a>
            <a
              href="https://github.com/Nabab-Hub/androdive/releases"
              className="transition hover:text-zinc-100"
            >
              Releases
            </a>
          </nav>

          <div className="flex items-center gap-2.5">
            <a
              href="https://github.com/Nabab-Hub/androdive"
              target="_blank"
              rel="noreferrer"
            >
              <Button variant="outline" size="sm">
                <Github className="h-3.5 w-3.5" />
                <span>GitHub</span>
              </Button>
            </a>
          </div>
        </div>
      </header>

      {/* Hero Section with Aceternity Spotlight + GridBackground */}
      <GridBackground className="overflow-hidden border-b border-zinc-900">
        <Spotlight
          className="-top-40 left-0 md:-top-20 md:left-60"
          fill="#6EA8FE"
        />

        <section className="mx-auto max-w-6xl px-6 pb-24 pt-20 md:pb-28 md:pt-28">
          <div className="grid items-center gap-12 lg:grid-cols-12">
            <div className="lg:col-span-7">
              <Badge variant="emerald" className="mb-6">
                <span className="h-1.5 w-1.5 rounded-full bg-emerald-400" />
                Gemini 4 Live • Android 10+
              </Badge>

              <h1 className="text-4xl font-semibold tracking-tight text-zinc-50 sm:text-5xl lg:text-6xl lg:leading-[1.08]">
                Skydive-style{" "}
                <span className="bg-gradient-to-r from-sky-400 to-emerald-400 bg-clip-text text-transparent">
                  real-time AI
                </span>{" "}
                for Android.
              </h1>

              <p className="mt-6 max-w-xl text-base leading-relaxed text-zinc-400 sm:text-lg">
                Stream your live Android screen and bidirectional PCM voice directly to{" "}
                <code className="rounded bg-zinc-900 px-1.5 py-0.5 font-mono text-xs text-zinc-200">
                  gemini-4-live
                </code>{" "}
                over WebSockets. Highlight UI, tap, swipe, and type via{" "}
                <code className="rounded bg-zinc-900 px-1.5 py-0.5 font-mono text-xs text-zinc-200">
                  AccessibilityService
                </code>{" "}
                with automatic multi-key rotation.
              </p>

              <div className="mt-8 flex flex-wrap items-center gap-4">
                <MovingBorderButton href="https://github.com/Nabab-Hub/androdive/releases/latest">
                  <Download className="h-4 w-4 text-sky-400" />
                  <span>Download Latest APK</span>
                </MovingBorderButton>

                <a
                  href="https://github.com/Nabab-Hub/androdive"
                  target="_blank"
                  rel="noreferrer"
                >
                  <Button variant="outline" size="lg">
                    <Github className="h-4 w-4" />
                    <span>Explore Source</span>
                    <ArrowUpRight className="h-3.5 w-3.5 text-zinc-500" />
                  </Button>
                </a>
              </div>

              <div className="mt-8 flex flex-wrap items-center gap-6 text-xs text-zinc-500">
                <span className="flex items-center gap-1.5">
                  <ShieldCheck className="h-3.5 w-3.5 text-emerald-400" />
                  Zero intermediate backend
                </span>
                <span className="flex items-center gap-1.5">
                  <KeyRound className="h-3.5 w-3.5 text-sky-400" />
                  Auto-rotating API key pool
                </span>
                <span className="flex items-center gap-1.5">
                  <Cpu className="h-3.5 w-3.5 text-zinc-400" />
                  Kotlin + Jetpack Compose
                </span>
              </div>
            </div>

            {/* Interactive Product Console */}
            <div className="lg:col-span-5">
              <div className="rounded-2xl border border-zinc-800 bg-zinc-950/90 shadow-2xl shadow-sky-950/20 backdrop-blur">
                {/* Tabs Header */}
                <div className="flex items-center justify-between border-b border-zinc-800 px-4 py-3">
                  <div className="flex items-center gap-1.5">
                    {TABS.map((tab) => (
                      <button
                        key={tab.id}
                        onClick={() => setActiveTab(tab.id)}
                        className={`rounded-md px-2.5 py-1 text-xs font-medium transition ${
                          activeTab === tab.id
                            ? "bg-zinc-800 text-zinc-100"
                            : "text-zinc-500 hover:text-zinc-300"
                        }`}
                      >
                        {tab.label}
                      </button>
                    ))}
                  </div>
                  <span className="flex items-center gap-1.5 font-mono text-[11px] text-emerald-400">
                    <span className="h-1.5 w-1.5 rounded-full bg-emerald-400 animate-pulse" />
                    WSS v1beta
                  </span>
                </div>

                {/* Tab Content */}
                <div className="p-5">
                  {activeTab === "session" && (
                    <div className="space-y-4">
                      {/* Floating Pill Preview */}
                      <div className="flex items-center justify-between rounded-full border border-sky-500/30 bg-zinc-900/95 px-3.5 py-2 text-xs">
                        <span className="flex items-center gap-1.5 font-semibold text-emerald-400">
                          <span className="h-2 w-2 rounded-full bg-emerald-400" />
                          Live
                        </span>
                        <div className="flex items-center gap-1.5">
                          <span className="inline-flex items-center gap-1 rounded-full bg-zinc-800 px-2.5 py-0.5 text-[11px] text-zinc-200">
                            <Mic className="h-3 w-3" /> Mic
                          </span>
                          <span className="inline-flex items-center gap-1 rounded-full bg-zinc-800 px-2.5 py-0.5 text-[11px] text-zinc-200">
                            <Pause className="h-3 w-3" /> Pause
                          </span>
                          <span className="inline-flex items-center rounded-full bg-rose-950/90 px-2 py-0.5 text-[11px] text-rose-300 border border-rose-500/30">
                            <X className="h-3 w-3" />
                          </span>
                        </div>
                      </div>

                      <div className="rounded-xl border border-zinc-800/80 bg-zinc-900/40 p-4 space-y-3">
                        <div className="flex items-center justify-between text-[11px] text-zinc-500 font-mono">
                          <span>MediaProjection • 720p JPEG</span>
                          <span>2 FPS</span>
                        </div>
                        <div className="relative rounded-lg border border-zinc-800 bg-zinc-950 p-3">
                          <div className="text-xs text-zinc-400">
                            User: &ldquo;Open Wi-Fi settings and turn on hotspot&rdquo;
                          </div>
                          <div className="mt-2 flex items-center justify-between rounded-md border border-emerald-500/30 bg-emerald-500/10 px-3 py-2">
                            <span className="font-mono text-xs text-emerald-300">
                              tap(x=842, y=318)
                            </span>
                            <MousePointerClick className="h-4 w-4 text-emerald-400" />
                          </div>
                        </div>
                      </div>
                    </div>
                  )}

                  {activeTab === "rotation" && (
                    <div className="space-y-2.5 font-mono text-xs">
                      <div className="flex items-center justify-between rounded-lg border border-rose-500/30 bg-rose-950/20 px-3 py-2.5 text-rose-300">
                        <span>Key #1 • AIzaSy...9f2A</span>
                        <span className="rounded bg-rose-500/20 px-1.5 py-0.5 text-[10px]">
                          429 QUOTA
                        </span>
                      </div>
                      <div className="flex items-center justify-between rounded-lg border border-emerald-500/30 bg-emerald-950/20 px-3 py-2.5 text-emerald-300">
                        <span>Key #2 • AIzaSy...4c8K</span>
                        <span className="rounded bg-emerald-500/20 px-1.5 py-0.5 text-[10px]">
                          ACTIVE
                        </span>
                      </div>
                      <div className="flex items-center justify-between rounded-lg border border-zinc-800 bg-zinc-900/50 px-3 py-2.5 text-zinc-400">
                        <span>Key #3 • AIzaSy...1mQ9</span>
                        <span className="rounded bg-zinc-800 px-1.5 py-0.5 text-[10px]">
                          STANDBY
                        </span>
                      </div>
                      <p className="pt-1 font-sans text-[11px] text-zinc-500">
                        ScreenStreamer &amp; AudioEngine stay alive while the WebSocket reconnects.
                      </p>
                    </div>
                  )}

                  {activeTab === "tools" && (
                    <pre className="overflow-x-auto rounded-xl border border-zinc-800 bg-zinc-900/60 p-3.5 font-mono text-[11px] leading-relaxed text-zinc-300">
{`{
  "toolCall": {
    "functionCalls": [{
      "name": "highlight_area",
      "args": { "x": 500, "y": 640, "label": "Confirm" }
    }, {
      "name": "tap",
      "args": { "x": 500, "y": 640 }
    }]
  }
}`}
                    </pre>
                  )}
                </div>
              </div>
            </div>
          </div>
        </section>
      </GridBackground>

      {/* Capabilities Bento Grid (Aceternity UI) */}
      <section id="capabilities" className="mx-auto max-w-6xl px-6 py-24">
        <div className="mb-12 max-w-2xl">
          <Badge className="mb-3">Architecture &amp; Capabilities</Badge>
          <h2 className="text-3xl font-semibold tracking-tight text-zinc-50 sm:text-4xl">
            Built for low-latency phone control
          </h2>
          <p className="mt-3 text-sm text-zinc-400 sm:text-base">
            Every subsystem runs natively on Android—from hardware-accelerated screen capture to echo-cancelled PCM audio and instant gesture dispatch.
          </p>
        </div>

        <BentoGrid>
          <BentoGridItem
            className="md:col-span-2"
            title="Continuous Screen & Bidirectional Voice"
            description="Streams downscaled 720p JPEG frames via MediaProjection alongside 16 kHz mic PCM and 24 kHz speaker PCM with instant barge-in."
            icon={<MonitorSmartphone className="h-4 w-4 text-sky-400" />}
            header={
              <div className="flex h-32 items-center justify-between rounded-lg border border-zinc-800/80 bg-zinc-900/50 px-6">
                <div className="space-y-1.5">
                  <div className="font-mono text-xs text-sky-400">
                    BidiGenerateContent
                  </div>
                  <div className="text-xs text-zinc-400">
                    video/jpeg + audio/pcm;rate=16000
                  </div>
                </div>
                <div className="flex items-end gap-1.5 h-12">
                  {[22, 40, 28, 46, 32, 44, 24].map((h, idx) => (
                    <motion.span
                      key={idx}
                      animate={{ height: [h * 0.4, h, h * 0.5] }}
                      transition={{
                        repeat: Infinity,
                        duration: 1.4,
                        delay: idx * 0.1,
                      }}
                      className="w-1.5 rounded-full bg-gradient-to-t from-sky-500 to-emerald-400"
                    />
                  ))}
                </div>
              </div>
            }
          />

          <BentoGridItem
            className="md:col-span-1"
            title="Multi-Key API Rotation"
            description="Paste multiple Gemini API keys. On 429 or RESOURCE_EXHAUSTED, Androdive rotates and reconnects automatically."
            icon={<KeyRound className="h-4 w-4 text-emerald-400" />}
            header={
              <div className="flex h-32 flex-col justify-center gap-2 rounded-lg border border-zinc-800/80 bg-zinc-900/50 p-4 font-mono text-[11px]">
                <div className="flex justify-between text-zinc-500">
                  <span>Key #1</span>
                  <span className="text-rose-400">EXHAUSTED</span>
                </div>
                <div className="flex justify-between text-zinc-200">
                  <span>Key #2</span>
                  <span className="text-emerald-400">CONNECTED</span>
                </div>
              </div>
            }
          />

          <BentoGridItem
            className="md:col-span-1"
            title="Accessibility Gesture Engine"
            description="Resolution-independent 0..1000 coordinate grid for tap, long_press, swipe, type_text, and navigation."
            icon={<MousePointerClick className="h-4 w-4 text-sky-400" />}
            header={
              <div className="relative flex h-32 items-center justify-center rounded-lg border border-zinc-800/80 bg-zinc-900/50 bg-dot-white/[0.16]">
                <div className="flex h-12 w-12 items-center justify-center rounded-full border border-emerald-400/60 bg-emerald-400/10">
                  <div className="h-3 w-3 rounded-full bg-emerald-400" />
                </div>
                <span className="ml-3 font-mono text-[11px] text-zinc-400">
                  (500, 500)
                </span>
              </div>
            }
          />

          <BentoGridItem
            className="md:col-span-2"
            title="Skydive-Style Floating Overlay & Annotations"
            description="A draggable WindowManager pill lets you mute, pause for instant manual takeover, or stop the session while visual tap rings highlight AI actions."
            icon={<Layers className="h-4 w-4 text-emerald-400" />}
            header={
              <div className="flex h-32 items-center justify-center rounded-lg border border-zinc-800/80 bg-zinc-900/50 px-4">
                <div className="flex items-center gap-3 rounded-full border border-zinc-700 bg-zinc-950 px-4 py-2 text-xs shadow-lg">
                  <span className="flex items-center gap-1.5 font-semibold text-emerald-400">
                    <Activity className="h-3.5 w-3.5" /> Live
                  </span>
                  <span className="h-3 w-[1px] bg-zinc-800" />
                  <span className="text-zinc-300">Mic</span>
                  <span className="text-zinc-300">Pause</span>
                  <span className="rounded-full bg-rose-500/20 px-2 py-0.5 text-rose-300">
                    Stop
                  </span>
                </div>
              </div>
            }
          />
        </BentoGrid>
      </section>

      {/* Quick Start */}
      <section
        id="setup"
        className="border-t border-zinc-900 bg-zinc-950/60 py-20"
      >
        <div className="mx-auto max-w-6xl px-6">
          <div className="mb-10 flex flex-col justify-between gap-4 sm:flex-row sm:items-end">
            <div>
              <Badge className="mb-3">Quick Start</Badge>
              <h2 className="text-2xl font-semibold tracking-tight text-zinc-50 sm:text-3xl">
                Running in under a minute
              </h2>
            </div>
            <div className="flex items-center gap-2 rounded-lg border border-zinc-800 bg-zinc-900/70 px-3 py-1.5 font-mono text-xs text-zinc-300">
              <Terminal className="h-3.5 w-3.5 text-sky-400" />
              ./gradlew assembleDebug
            </div>
          </div>

          <div className="grid gap-4 md:grid-cols-3">
            {[
              {
                step: "01",
                title: "Install the APK",
                desc: "Download the latest release APK from GitHub Releases on any Android 10+ device.",
              },
              {
                step: "02",
                title: "Grant Permissions",
                desc: "Enable Microphone, Display Over Other Apps, and Androdive Accessibility Service.",
              },
              {
                step: "03",
                title: "Add Keys & Start",
                desc: "Paste one or more Gemini API keys (one per line) and tap Start Androdive.",
              },
            ].map((item) => (
              <div
                key={item.step}
                className="rounded-xl border border-zinc-800/90 bg-zinc-950 p-6"
              >
                <div className="font-mono text-xs font-semibold text-emerald-400">
                  STEP {item.step}
                </div>
                <h3 className="mt-2 text-base font-semibold text-zinc-100">
                  {item.title}
                </h3>
                <p className="mt-2 text-sm text-zinc-400">{item.desc}</p>
              </div>
            ))}
          </div>
        </div>
      </section>

      {/* Footer */}
      <footer className="border-t border-zinc-900 py-10">
        <div className="mx-auto flex max-w-6xl flex-col items-center justify-between gap-4 px-6 text-xs text-zinc-500 sm:flex-row">
          <div className="flex items-center gap-2">
            <img
              src={`${BASE_PATH}/logo.png`}
              alt="Androdive"
              className="h-5 w-5 object-contain"
            />
            <span>Androdive • MIT License</span>
          </div>
          <div className="flex items-center gap-6">
            <a
              href="https://github.com/Nabab-Hub/androdive"
              className="hover:text-zinc-200"
            >
              GitHub
            </a>
            <a
              href="https://github.com/Nabab-Hub/androdive/releases"
              className="hover:text-zinc-200"
            >
              Releases
            </a>
            <a
              href="https://github.com/Nabab-Hub/androdive/blob/main/docs/ARCHITECTURE.md"
              className="hover:text-zinc-200"
            >
              Architecture
            </a>
          </div>
        </div>
      </footer>
    </div>
  );
}
