// 실행: node supabase/functions/finpop-news/handler.test.mjs  (외부 API는 가짜 응답으로 대체)
import { createHandler } from "./handler.mjs";
import assert from "node:assert";
const B="https://x.supabase.co/functions/v1/finpop-news";
const get=async(h,p)=>{const r=await h(new Request(B+p));return [r.status,await r.json()];};
// sample mode
let h=createHandler({env:{}});
let [s,b]=await get(h,"/v1/news?category=STOCK&size=2");
assert.equal(s,200); assert.equal(b.data.isSample,true); assert.equal(b.data.items.length,2); assert.equal(b.data.hasNext,true);
[s,b]=await get(h,"/v1/news?size=99"); assert.equal(s,400); assert.equal(b.error.code,"INVALID_SEARCH");
[s,b]=await get(h,"/v1/market-indicators"); assert.equal(b.data.items.length,5);
[s,b]=await get(h,"/v1/market-indicators?symbols=BTC"); assert.equal(s,400);
// live mode with mocks
const calls=[];
const fetcher=async(u,o)=>{u=String(u);calls.push(u);
 if(u.includes("naverapihub")) return Response.json({total:25,items:[{title:"<b>코스피</b> &quot;상승&quot;",description:"설명 &amp; 내용",originallink:"https://www.hankyung.com/a/1",link:"https://n.news.naver.com/1",pubDate:"Tue, 15 Dec 2026 10:00:00 +0900"}]});
 if(u.includes("getStockMarketIndex")) return Response.json({response:{body:{items:{item:[{basDt:"20261211",clpr:"2,480.1",vs:"-5",fltRt:"-0.2"},{basDt:"20261214",clpr:"2500.5",vs:"20.4",fltRt:"0.82"}]}}}});
 if(u.includes("koreaexim")){ const d=new URL(u).searchParams.get("searchdate");
   if(d==="20261216") return Response.json([]);
   if(d==="20261215") return Response.json([{result:1,cur_unit:"USD",deal_bas_r:"1,400.5"},{result:1,cur_unit:"JPY(100)",deal_bas_r:"930"}]);
   return Response.json([{result:1,cur_unit:"USD",deal_bas_r:"1,390.0"},{result:1,cur_unit:"JPY(100)",deal_bas_r:"935"}]);}
 return new Response("no",{status:500});};
h=createHandler({env:{NAVER_CLIENT_ID:"i",NAVER_CLIENT_SECRET:"s",DATA_GO_KR_SERVICE_KEY:"k",KOREAEXIM_API_KEY:"f"},fetcher,now:()=>new Date("2026-12-16T01:00:00Z")});
[s,b]=await get(h,"/v1/news?q=코스피&page=1&size=10");
assert.equal(s,200); const it=b.data.items[0];
assert.equal(it.title,'코스피 "상승"'); assert.equal(it.description,"설명 & 내용"); assert.equal(it.sourceName,"hankyung.com");
assert.equal(it.publishedAt,"2026-12-15T01:00:00.000Z"); assert.equal(b.data.hasNext,true); assert.equal(b.data.isSample,false);
[s,b]=await get(h,"/v1/market-indicators");
const m=Object.fromEntries(b.data.items.map(i=>[i.symbol,i]));
assert.equal(m.KOSPI.value,2500.5); assert.equal(m.KOSPI.baseDate,"2026-12-14");
assert.equal(m.USD_KRW.value,1400.5); assert.equal(m.USD_KRW.change,10.5); assert.equal(m.USD_KRW.baseDate,"2026-12-15");
assert.equal(m.EUR_KRW.status,"UNAVAILABLE"); assert.equal(m.JPY_KRW.change,-5);
// caching: second call no new fetch
const n=calls.length; await get(h,"/v1/market-indicators"); assert.equal(calls.length,n);
// upstream failure
h=createHandler({env:{NAVER_CLIENT_ID:"i",NAVER_CLIENT_SECRET:"s"},fetcher:async()=>new Response("x",{status:500})});
[s,b]=await get(h,"/v1/news"); assert.equal(s,503); assert.equal(b.error.code,"NEWS_UPSTREAM_UNAVAILABLE");
[s,b]=await get(h,"/v1/nope"); assert.equal(s,404);
// 환율 8일치는 병렬 조회, 느린 공급원은 제한 시간 안에 "조회 불가"로 처리
let inflight=0,maxInflight=0;
const slow=async(u)=>{u=String(u);inflight++;maxInflight=Math.max(maxInflight,inflight);
 await new Promise(r=>setTimeout(r,u.includes("koreaexim")?300:20));inflight--;
 if(u.includes("koreaexim")) return Response.json([]);
 return Response.json({response:{body:{items:{item:[{basDt:"20261214",clpr:"2500",vs:"1",fltRt:"0.04"}]}}}});};
h=createHandler({env:{DATA_GO_KR_SERVICE_KEY:"k",KOREAEXIM_API_KEY:"f"},fetcher:slow,deadlineMs:150});
const t0=Date.now();[s,b]=await get(h,"/v1/market-indicators");const took=Date.now()-t0;
const mm=Object.fromEntries(b.data.items.map(i=>[i.symbol,i]));
assert.equal(mm.KOSPI.status,"AVAILABLE"); assert.equal(mm.USD_KRW.status,"UNAVAILABLE");
assert.ok(took<280,"deadline respected: "+took); assert.ok(maxInflight>=8,"parallel: "+maxInflight);
console.log("all ok");
