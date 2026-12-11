<?php
declare(strict_types=1);
require_once __DIR__ . '/i18n.php';
?><!doctype html>
<html lang="<?= htmlspecialchars($htmlLang, ENT_QUOTES, 'UTF-8') ?>" dir="<?= $htmlDir ?>">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1">
<title><?= htmlspecialchars(wt('Fila - Administração'), ENT_QUOTES, 'UTF-8') ?></title>
<style>
body{font-family:system-ui,sans-serif;margin:0;background:#f5f6f8;color:#20242a}
header{padding:18px 24px;background:#fff;border-bottom:1px solid #ddd;display:flex;gap:12px;align-items:center;flex-wrap:wrap}
main{padding:24px;max-width:1400px;margin:auto}
.cards{display:grid;grid-template-columns:repeat(auto-fit,minmax(170px,1fr));gap:12px;margin-bottom:20px}
.card{background:#fff;border:1px solid #ddd;border-radius:10px;padding:16px}
.card b{font-size:28px;display:block;margin-top:6px}
table{width:100%;border-collapse:collapse;background:#fff;border:1px solid #ddd}
th,td{padding:10px;border-bottom:1px solid #eee;text-align:left}
th{background:#fafafa;position:sticky;top:0}
button,input{font:inherit;padding:8px 10px}
button{cursor:pointer}
.actions{display:flex;gap:5px;flex-wrap:wrap}
.status{font-weight:600}
.error{color:#a00}
small{color:#666}
</style>
</head>
<body>
<header>
  <strong><?= htmlspecialchars(wt('Projeto Fila — Administração'), ENT_QUOTES, 'UTF-8') ?></strong>
  <a href="panels.php"><?= htmlspecialchars(wt('Painéis TV'), ENT_QUOTES, 'UTF-8') ?></a>
  <a href="media.php"><?= htmlspecialchars(wt('Mídia'), ENT_QUOTES, 'UTF-8') ?></a>
  <a href="releases.php"><?= htmlspecialchars(wt('Releases'), ENT_QUOTES, 'UTF-8') ?></a>
  <?= renderLangSelector() ?>
  <input id="token" type="password" placeholder="<?= htmlspecialchars(wt('Token administrativo'), ENT_QUOTES, 'UTF-8') ?>">
  <button onclick="saveToken()"><?= htmlspecialchars(wt('Conectar'), ENT_QUOTES, 'UTF-8') ?></button>
  <button onclick="refreshAll()"><?= htmlspecialchars(wt('Atualizar'), ENT_QUOTES, 'UTF-8') ?></button>
  <span id="msg"></span>
</header>
<main>
  <div class="cards" id="cards"></div>
  <h2><?= htmlspecialchars(wt('Senhas recentes'), ENT_QUOTES, 'UTF-8') ?></h2>
  <div style="overflow:auto;max-height:65vh">
    <table>
      <thead><tr>
        <th><?= htmlspecialchars(wt('Senha'), ENT_QUOTES, 'UTF-8') ?></th><th><?= htmlspecialchars(wt('Fila'), ENT_QUOTES, 'UTF-8') ?></th><th><?= htmlspecialchars(wt('Prioridade'), ENT_QUOTES, 'UTF-8') ?></th><th><?= htmlspecialchars(wt('Status'), ENT_QUOTES, 'UTF-8') ?></th>
        <th><?= htmlspecialchars(wt('Guichê'), ENT_QUOTES, 'UTF-8') ?></th><th><?= htmlspecialchars(wt('Emitida'), ENT_QUOTES, 'UTF-8') ?></th><th><?= htmlspecialchars(wt('Chamada'), ENT_QUOTES, 'UTF-8') ?></th><th><?= htmlspecialchars(wt('Ações'), ENT_QUOTES, 'UTF-8') ?></th>
      </tr></thead>
      <tbody id="rows"></tbody>
    </table>
  </div>
</main>
<?= renderWebI18nScript() ?>
<script>
const tokenEl=document.getElementById('token');
tokenEl.value=localStorage.getItem('filaAdminToken')||'';
function headers(){return {'X-Admin-Token':tokenEl.value,'Content-Type':'application/json'}}
function saveToken(){localStorage.setItem('filaAdminToken',tokenEl.value);refreshAll()}
function fmtSec(v){v=Number(v||0); return v<60?Math.round(v)+' s':(v/60).toFixed(1)+' min'}
async function api(url,opt={}) {
  const r=await fetch(url,{...opt,headers:{...headers(),...(opt.headers||{})}});
  const j=await r.json();
  if(!r.ok||!j.ok) throw new Error(j.error||'Falha na requisição');
  return j;
}
async function refreshStats(){
  const j=await api('api/stats.php');
  const m=j.metrics;
  const cards=[
    [WT('Aguardando'),m.aguardando],[WT('Chamadas'),m.chamadas],[WT('Em atendimento'),m.em_atendimento],
    [WT('Finalizadas hoje'),m.finalizadas_hoje],[WT('Ausentes hoje'),m.ausentes_hoje],
    [WT('Canceladas hoje'),m.canceladas_hoje],[WT('Espera média'),fmtSec(m.espera_media_seg)],
    [WT('Atendimento médio'),fmtSec(m.atendimento_medio_seg)]
  ];
  document.getElementById('cards').innerHTML=cards.map(c=>'<div class="card"><small>'+c[0]+'</small><b>'+(c[1]??0)+'</b></div>').join('');
}
function buttons(t){
  const c=JSON.stringify(t.codigo);
  const g=JSON.stringify(t.guiche||'');
  let a=[];
  if(t.status==='CHAMADA') a.push('<button onclick=act("INICIAR",'+c+','+g+')>'+WT('Iniciar')+'</button>');
  if(t.status==='EM_ATENDIMENTO') a.push('<button onclick=act("FINALIZAR",'+c+','+g+')>'+WT('Finalizar')+'</button>');
  if(['CHAMADA','EM_ATENDIMENTO'].includes(t.status)) a.push('<button onclick=act("AUSENTE",'+c+','+g+')>'+WT('Ausente')+'</button>');
  if(['AGUARDANDO','CHAMADA','EM_ATENDIMENTO'].includes(t.status)) a.push('<button onclick=cancelTicket('+c+','+g+')>Cancelar</button>');
  return a.join('');
}
async function refreshTickets(){
  const j=await api('api/tickets.php?limit=200');
  document.getElementById('rows').innerHTML=j.tickets.map(t=>'<tr>'+
    '<td>'+t.codigo+'</td><td>'+t.fila_id+'</td><td>'+t.prioridade+'</td>'+
    '<td class="status">'+t.status+'</td><td>'+(t.guiche||'')+'</td>'+
    '<td>'+t.emitida_em+'</td><td>'+(t.chamada_em||'')+'</td>'+
    '<td><div class="actions">'+buttons(t)+'</div></td></tr>').join('');
}
async function act(action,codigo,guiche,motivo=''){
  try{
    await api('api/action.php',{method:'POST',body:JSON.stringify({action,codigo,guiche,motivo})});
    await refreshAll();
  }catch(e){showError(e)}
}
function cancelTicket(codigo,guiche){
  const motivo=prompt('Motivo do cancelamento:','');
  if(motivo===null)return;
  act('CANCELAR',codigo,guiche,motivo);
}
function showError(e){document.getElementById('msg').innerHTML='<span class="error">'+e.message+'</span>'}
async function refreshAll(){
  document.getElementById('msg').textContent='Carregando...';
  try{await Promise.all([refreshStats(),refreshTickets()]);document.getElementById('msg').textContent='Atualizado';}
  catch(e){showError(e)}
}
if(tokenEl.value) refreshAll();
setInterval(()=>{if(tokenEl.value) refreshAll()},15000);
</script>
</body>
</html>
