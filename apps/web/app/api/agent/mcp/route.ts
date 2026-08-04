import { NextRequest, NextResponse } from "next/server";

const AGENT_BASE_URL = process.env.NEXT_PUBLIC_AGENT_API_URL || "http://127.0.0.1:9840";

export async function GET() {
  try {
    const response = await fetch(`${AGENT_BASE_URL}/agent/mcp`, {
      method: "GET",
      headers: {
        "Content-Type": "application/json",
      },
    });

    const data = await response.json();
    return NextResponse.json(data);
  } catch (error) {
    return NextResponse.json(
      { success: false, message: "Failed to fetch MCP servers" },
      { status: 500 }
    );
  }
}

export async function POST(request: NextRequest) {
  try {
    const body = await request.json();
    const response = await fetch(`${AGENT_BASE_URL}/agent/mcp`, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
      },
      body: JSON.stringify(body),
    });

    const data = await response.json();
    return NextResponse.json(data);
  } catch (error) {
    return NextResponse.json(
      { success: false, message: "Failed to add MCP server" },
      { status: 500 }
    );
  }
}
