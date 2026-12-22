package br.geoshift

data class GpsGuide(val device:String,val title:String,val instructions:String,val target:String) {
    companion object {
        fun forDevice(maker:String,model:String,enabled:Boolean,en:Boolean):GpsGuide {
            fun text(pt:String,english:String)=if(en) english else pt
            val samsung=maker.equals("samsung",true)
            val device=when {
                samsung && model.startsWith("SM-A175",true) -> "Galaxy A17 4G"
                samsung -> "Samsung Galaxy"
                else -> "Android"
            }
            val about=text("Sobre o telefone","About phone")
            val developer=text("Opções do desenvolvedor","Developer options")
            if(enabled) return GpsGuide(device,text("2 de 2   •   Escolha o GeoShift","2 of 2   •   Choose GeoShift"),
                text("Em $developer, procure a seção Localização, perto do fim da lista. Toque em Selecionar app de localização simulada e escolha GeoShift. Depois, volte ao app.",
                    "In $developer, find Location near the bottom. Tap Select mock location app, choose GeoShift and return here."),developer)
            val path=if(samsung) text("$about → Informações do software → Número de compilação","$about → Software information → Build number")
                     else text("$about → Número da versão ou Número de compilação","$about → Build number")
            return GpsGuide(device,text("1 de 2   •   Habilite o menu","1 of 2   •   Enable the menu"),
                path+text("\n\nToque várias vezes nesse número até aparecer a confirmação. Se o Android pedir, confirme o PIN na tela do sistema. Volte ao GeoShift para a próxima etapa.",
                    "\n\nTap the number repeatedly until confirmed. Enter your PIN in Android if prompted. Return to GeoShift for the next step."),about)
        }
    }
}
