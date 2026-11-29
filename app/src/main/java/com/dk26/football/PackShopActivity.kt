package com.dk26.football

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.time.LocalDate

class PackShopActivity:Activity(){
    private lateinit var economy:PackEconomy;private lateinit var wallet:TextView;private lateinit var list:LinearLayout
    override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);requestedOrientation=android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE;window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        @Suppress("DEPRECATION") window.decorView.systemUiVisibility=View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
        economy=PackEconomy(this);val root=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(18),dp(10),dp(18),dp(8));background=GradientDrawable(GradientDrawable.Orientation.TL_BR,intArrayOf(Color.rgb(8,18,38),Color.rgb(27,24,58),Color.rgb(9,54,43)))}
        root.addView(label("BOUTIQUE DK 26",28f,Color.WHITE));wallet=label("",17f,Color.YELLOW);root.addView(wallet);root.addView(label("Packs hors ligne • 3 000 gemmes chacun • aucune dépense réelle",12f,Color.LTGRAY))
        val sc=ScrollView(this);list=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL};sc.addView(list);root.addView(sc,LinearLayout.LayoutParams(-1,0,1f));root.addView(Button(this).apply{text="RETOUR";setOnClickListener{finish()}});setContentView(root);refresh()
    }
    private fun refresh(){wallet.text="GEMMES : ${economy.gems()} • COLLECTION : ${economy.collection().size}";list.removeAllViews()
        list.addView(Button(this).apply{text="RÉCOMPENSE QUOTIDIENNE +50 GEMMES";setOnClickListener{val ok=economy.claimDailyGems(LocalDate.now().toString());toast(if(ok)"50 gemmes ajoutées" else "Déjà récupérée aujourd'hui");refresh()}})
        PackEconomy.Pack.entries.forEach{pack->val panel=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(12),dp(8),dp(12),dp(8));background=GradientDrawable(GradientDrawable.Orientation.TL_BR,intArrayOf(Color.rgb(24,64,82),Color.rgb(63,39,91),Color.rgb(115,82,27))).apply{cornerRadius=dp(14).toFloat();setStroke(dp(1),Color.YELLOW)}}
            panel.addView(label(pack.title,20f,Color.WHITE));panel.addView(label("${pack.cards} carte(s) • ${pack.cost} gemmes • garantie note ${if(pack.guaranteedRating==0)"non" else pack.guaranteedRating}+",13f,Color.LTGRAY));panel.addView(label("Probabilités par carte : 98+ 1%, 95–97 3%, 90–94 8%, 85–89 18%, autres 70% avant filtre de garantie",11f,Color.WHITE))
            panel.addView(Button(this).apply{text="OUVRIR • 3 000 GEMMES";setOnClickListener{val result=economy.buy(pack);if(result==null)toast("Gemmes insuffisantes")else{result.players.forEach{offer->runCatching{PlayerCatalog.add(offer.toFootballPlayer())}};android.app.AlertDialog.Builder(this@PackShopActivity).setTitle("PACK OUVERT !").setMessage(result.players.joinToString("\n"){"${it.overall} • ${it.fullName} • ${it.position}"}+(if(result.duplicateCoins>0)"\n+${result.duplicateCoins} pièces pour les doublons" else "")).setPositiveButton("OK"){_,_->refresh()}.show()}}})
            list.addView(panel,LinearLayout.LayoutParams(-1,-2).apply{setMargins(0,dp(5),0,dp(5))})
        }
    }
    private fun toast(s:String)=Toast.makeText(this,s,Toast.LENGTH_SHORT).show()
    private fun label(v:String,size:Float,color:Int)=TextView(this).apply{text=v;textSize=size;setTextColor(color);typeface=Typeface.DEFAULT_BOLD;gravity=android.view.Gravity.CENTER;setPadding(dp(4),dp(3),dp(4),dp(3))}
    private fun dp(v:Int)=(v*resources.displayMetrics.density).toInt()
}
