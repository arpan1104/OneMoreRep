import "jsr:@supabase/functions-js/edge-runtime.d.ts";
import { createClient } from "jsr:@supabase/supabase-js@2";

const ADMIN_EMAIL = "arpansuryawanshi1104@gmail.com";
const UUID_REGEX = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;

const corsHeaders = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type",
  "Access-Control-Allow-Methods": "POST, OPTIONS",
};

function jsonResponse(body: Record<string, unknown>, status = 200): Response {
  return new Response(JSON.stringify(body), {
    status,
    headers: {
      ...corsHeaders,
      "Content-Type": "application/json",
    },
  });
}

function resolveServiceKey(): string {
  const legacy = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY") ?? "";
  if (legacy) return legacy;
  const secretKeysJson = Deno.env.get("SUPABASE_SECRET_KEYS") ?? "";
  if (secretKeysJson) {
    try {
      const parsed = JSON.parse(secretKeysJson) as Record<string, string>;
      return parsed.default ?? Object.values(parsed)[0] ?? "";
    } catch {
      return "";
    }
  }
  return "";
}

Deno.serve(async (req: Request) => {
  if (req.method === "OPTIONS") {
    return new Response(null, { status: 204, headers: corsHeaders });
  }
  if (req.method !== "POST") {
    return jsonResponse({ error: "Method not allowed" }, 405);
  }

  try {
    const authHeader = req.headers.get("Authorization") ?? "";
    const jwt = authHeader.replace(/^Bearer\s+/i, "").trim();
    if (!jwt) {
      return jsonResponse({ error: "Missing authorization token" }, 401);
    }

    const supabaseUrl = Deno.env.get("SUPABASE_URL") ?? "";
    const serviceKey = resolveServiceKey();
    if (!supabaseUrl || !serviceKey) {
      return jsonResponse({ error: "Server configuration missing" }, 500);
    }

    const supabaseAdmin = createClient(supabaseUrl, serviceKey, {
      auth: {
        autoRefreshToken: false,
        persistSession: false,
      },
    });

    const {
      data: { user: caller },
      error: callerError,
    } = await supabaseAdmin.auth.getUser(jwt);

    if (callerError || !caller) {
      return jsonResponse({ error: callerError?.message ?? "Invalid session" }, 401);
    }

    const callerEmail = (caller.email ?? "").trim().toLowerCase();
    if (callerEmail !== ADMIN_EMAIL) {
      return jsonResponse({ error: "Forbidden: admin privileges required" }, 403);
    }

    let payload: { target_user_id?: unknown } = {};
    try {
      payload = await req.json();
    } catch {
      return jsonResponse({ error: "Invalid JSON request body" }, 400);
    }

    const targetUserId =
      typeof payload.target_user_id === "string" ? payload.target_user_id.trim().toLowerCase() : "";

    if (!UUID_REGEX.test(targetUserId)) {
      return jsonResponse({ error: "Valid target_user_id UUID is required" }, 400);
    }
    if (targetUserId === caller.id.toLowerCase()) {
      return jsonResponse({ error: "Cannot delete the active admin account" }, 400);
    }

    // Remove all user-owned and friend-linked rows explicitly so Realtime notifies active clients
    const deletions = [
      supabaseAdmin.from("app_notifications").delete().eq("target_user_id", targetUserId),
      supabaseAdmin.from("crew_friends").delete().eq("user_id", targetUserId),
      supabaseAdmin.from("crew_friends").delete().eq("friend_id", targetUserId),
      supabaseAdmin.from("pr_entries").delete().eq("user_id", targetUserId),
      supabaseAdmin.from("personal_records").delete().eq("user_id", targetUserId),
      supabaseAdmin.from("body_weights").delete().eq("user_id", targetUserId),
      supabaseAdmin.from("body_measurements").delete().eq("user_id", targetUserId),
      supabaseAdmin.from("custom_exercises").delete().eq("created_by", targetUserId),
    ];

    for (const op of deletions) {
      const { error } = await op;
      if (error) {
        return jsonResponse({ error: `Failed erasing user data: ${error.message}` }, 500);
      }
    }

    const { error: profileErr } = await supabaseAdmin
      .from("profiles")
      .delete()
      .eq("id", targetUserId);
    if (profileErr) {
      return jsonResponse({ error: `Failed deleting user profile: ${profileErr.message}` }, 500);
    }

    // Hard-delete auth.users (sessions, refresh tokens, identities, email login)
    const { error: authDeleteErr } = await supabaseAdmin.auth.admin.deleteUser(targetUserId, false);
    if (authDeleteErr && !/user not found/i.test(authDeleteErr.message)) {
      return jsonResponse({ error: `Failed deleting auth account: ${authDeleteErr.message}` }, 400);
    }

    return jsonResponse({
      deleted: true,
      target_user_id: targetUserId,
    });
  } catch (err) {
    const message = err instanceof Error ? err.message : "Unexpected error";
    return jsonResponse({ error: message }, 500);
  }
});
