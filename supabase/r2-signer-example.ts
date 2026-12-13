// Exemplo de Supabase Edge Function (Deno) para gerar URL assinada do Cloudflare R2.
// Nunca coloque chaves do R2 (R2_ACCESS_KEY_ID / R2_SECRET_ACCESS_KEY) no app Android!
// Salve essas variáveis apenas nos Secrets das Edge Functions do Supabase.

import { S3Client, PutObjectCommand } from "npm:@aws-sdk/client-s3@3";
import { getSignedUrl } from "npm:@aws-sdk/s3-request-presigner@3";
import { createClient } from "npm:@supabase/supabase-js@2";

const s3 = new S3Client({
  region: "auto",
  endpoint: `https://${Deno.env.get("R2_ACCOUNT_ID")}.r2.cloudflarestorage.com`,
  credentials: {
    accessKeyId: Deno.env.get("R2_ACCESS_KEY_ID")!,
    secretAccessKey: Deno.env.get("R2_SECRET_ACCESS_KEY")!,
  },
});

Deno.serve(async (req) => {
  if (req.method !== "POST") {
    return new Response("Method Not Allowed", { status: 405 });
  }

  const authHeader = req.headers.get("Authorization") ?? "";
  const supabase = createClient(
    Deno.env.get("SUPABASE_URL")!,
    Deno.env.get("SUPABASE_ANON_KEY")!,
    { global: { headers: { Authorization: authHeader } } }
  );

  const { data: { user }, error } = await supabase.auth.getUser();
  if (error || !user) {
    return Response.json({ error: "Não autenticado" }, { status: 401 });
  }

  const body = await req.json();
  const contentType = typeof body.contentType === "string" && body.contentType.startsWith("video/")
    ? body.contentType
    : "video/mp4";
  const key = `videos/${user.id}/${crypto.randomUUID()}.mp4`;

  const uploadUrl = await getSignedUrl(
    s3,
    new PutObjectCommand({
      Bucket: Deno.env.get("R2_BUCKET_NAME")!,
      Key: key,
      ContentType: contentType,
    }),
    { expiresIn: 300 }
  );

  const publicBase = (Deno.env.get("R2_PUBLIC_BASE_URL") ?? "").replace(/\/+$/, "");
  return Response.json({
    uploadUrl,
    publicUrl: `${publicBase}/${key}`,
    key,
  });
});
