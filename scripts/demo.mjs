// Recorre el sistema completo a través del gateway: node scripts/demo.mjs [pedidos extra]
import { readFileSync } from "node:fs";
import { randomUUID } from "node:crypto";

const env = Object.fromEntries(readFileSync(new URL("../.env", import.meta.url), "utf8")
  .split(/\r?\n/).filter((l) => /^\w+=/.test(l)).map((l) => [l.slice(0, l.indexOf("=")), l.slice(l.indexOf("=") + 1)]));
const API = process.env.API ?? "http://localhost:9080";
let token;

async function pedir(ruta, { cuerpo, clave } = {}) {
  const r = await fetch(API + ruta, {
    method: cuerpo ? "POST" : "GET",
    headers: { "content-type": "application/json", ...(token && { authorization: `Bearer ${token}` }), ...(clave && { "idempotency-key": clave }) },
    body: cuerpo && JSON.stringify(cuerpo),
  });
  if (!r.ok) throw new Error(`${ruta} respondió ${r.status}: ${await r.text()}`);
  return r.json();
}

const esperar = (ms) => new Promise((listo) => setTimeout(listo, ms));

async function comprar(sku, cantidad, tokenPago) {
  let p = await pedir("/api/pedidos", { clave: randomUUID(), cuerpo: { lineas: [{ sku, cantidad }], tokenPago } });
  for (let i = 0; i < 60 && ["PENDIENTE", "RESERVADO"].includes(p.estado); i++) {
    await esperar(500);
    p = await pedir(`/api/pedidos/${p.id}`);
  }
  return p;
}

const stock = async (sku) => (await pedir(`/api/productos/${sku}`)).disponible;
function comprobar(nombre, real, esperado) {
  const bien = real === esperado;
  console.log(`${bien ? "bien" : "MAL "}  ${nombre}: ${real}`);
  if (!bien) process.exitCode = 1;
}

({ token } = await pedir("/auth/token", { cuerpo: { usuario: env.DEMO_USUARIO, clave: env.DEMO_CLAVE } }));
const antes = await stock("CAFE-250");
comprobar("Compra normal", (await comprar("CAFE-250", 2, "tok_aprobado")).estado, "PAGADO");
comprobar("Stock descontado", await stock("CAFE-250"), antes - 2);
comprobar("Tarjeta sin fondos", (await comprar("CAFE-250", 5, "tok_sin_fondos")).estado, "CANCELADO");
for (let i = 0; i < 20 && (await stock("CAFE-250")) !== antes - 2; i++) await esperar(500);
comprobar("Stock devuelto", await stock("CAFE-250"), antes - 2);
comprobar("Más de lo que hay", (await comprar("TAZA-01", 900, "tok_aprobado")).estado, "RECHAZADO");

for (let i = 0; i < Number(process.argv[2] ?? 0); i++) {
  const sku = ["QUINUA-1K", "CAFE-250", "QUINUA-1K", "CACAO-100", "MIEL-500"][i % 5];
  await stock(sku);
  await comprar(sku, 1, i % 6 ? "tok_aprobado" : "tok_sin_fondos");
}
console.log("Último aviso:", (await pedir("/api/notificaciones"))[0]?.texto);
