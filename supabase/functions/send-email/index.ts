
// recibe un pedido HTTP (desde la app Android) con los datos del mail a enviar, y usa la API de Resend para mandarlo de verdad
// no corre en el celular, corre en los servidores de Supabase

Deno.serve(async (req: Request) => {
  try {
    // destinatario app android, asunto y mensajeHtml vienen en el body del pedido HTTP
    const { destinatario, asunto, mensajeHtml } = await req.json();

    if (!destinatario || !asunto || !mensajeHtml) {
      return new Response(
        JSON.stringify({ error: "Faltan datos: destinatario, asunto o mensajeHtml" }),
        { status: 400, headers: { "Content-Type": "application/json" } }
      );
    }

    // el que tenga acceso al dashboard tiene a mano la api key secreta.
    const RESEND_API_KEY = Deno.env.get("RESEND_API_KEY");

    // manda el mail usando la API de Resend
    const respuesta = await fetch("https://api.resend.com/emails", {
      method: "POST",
      headers: {
        "Authorization": `Bearer ${RESEND_API_KEY}`,
        "Content-Type": "application/json",
      },
      body: JSON.stringify({
        from: Deno.env.get("EMAIL_FROM") || "Sabores Restaurante <onboarding@resend.dev>",
        reply_to: "contacto@saboresrestaurante.com",
        to: destinatario,
        subject: asunto,
        html: mensajeHtml,
      }),
    });

    const resultado = await respuesta.json();

    return new Response(JSON.stringify(resultado), {
      status: respuesta.status,
      headers: { "Content-Type": "application/json" },
    });

  } catch (error) {
    return new Response(
      JSON.stringify({ error: "Error interno al enviar el mail", detalle: String(error) }),
      { status: 500, headers: { "Content-Type": "application/json" } }
    );
  }
});