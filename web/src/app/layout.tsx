import type { Metadata } from "next";
import { Inter, JetBrains_Mono } from "next/font/google";
import "./globals.css";

const inter = Inter({ subsets: ["latin"], variable: "--font-sans" });
const mono = JetBrains_Mono({ subsets: ["latin"], variable: "--font-mono" });

export const metadata: Metadata = {
  title: "Androdive — Real-Time AI Screen & Voice Agent for Android",
  description:
    "Androdive brings OpenAI Skydive-style real-time AI to Android. Powered by Gemini 4 Live with live screen streaming, voice barge-in, Accessibility UI control, and multi-key rotation.",
  openGraph: {
    title: "Androdive — Real-Time AI Screen & Voice Agent for Android",
    description:
      "Skydive-style real-time AI for Android powered by Gemini 4 Live with automatic multi-key rotation.",
    type: "website",
    url: "https://nabab-hub.github.io/androdive/",
  },
  twitter: {
    card: "summary_large_image",
    title: "Androdive — Real-Time AI for Android",
    description:
      "Live screen streaming, bidirectional voice, and Accessibility UI control powered by Gemini 4 Live.",
  },
};

export default function RootLayout({
  children,
}: Readonly<{
  children: React.ReactNode;
}>) {
  return (
    <html lang="en" className="dark">
      <body className={`${inter.variable} ${mono.variable} font-sans bg-zinc-950 text-zinc-100`}>
        {children}
      </body>
    </html>
  );
}
