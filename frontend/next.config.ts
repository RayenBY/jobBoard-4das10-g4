import type { NextConfig } from "next";

const nextConfig: NextConfig = {
  output: "standalone", // a small server folder, for the Docker image
  agentRules: false,
  poweredByHeader: false,
  turbopack: {
    rules: { "*.css": { loaders: ["@tailwindcss/turbopack"], as: "*.css" } },
  },
};

export default nextConfig;
