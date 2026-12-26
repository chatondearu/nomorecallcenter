<script setup lang="ts">
import { repoUrl } from '../utils/links'

// Public terms: plain static text, readable without sign-in.
// Keep it in step with `pages/privacy.vue` and ADR-017.
useHead({
  title: 'Conditions d’utilisation / Terms of Service · NoMoreCallCenter',
})

const contact = 'contact@neomatix.ltd'
const h2 = 'text-headline-md'
const h3 = 'text-title-md mt-md'
</script>

<template>
  <div class="site min-h-dvh bg-system-background text-system-on-background">
    <header class="mx-auto max-w-3xl w-full flex flex-wrap items-center justify-between gap-sm px-md py-md">
      <a href="/" class="flex" translate="no">
        <BrandLogo />
      </a>
      <nav class="flex gap-md" aria-label="Langue / Language">
        <a class="site-link" href="#fr" lang="fr">Français</a>
        <a class="site-link" href="#en" lang="en">English</a>
      </nav>
    </header>

    <main class="mx-auto max-w-3xl w-full flex flex-col gap-xl px-md py-lg [&_ul]:list-disc [&_ul]:pl-lg">
      <h1 class="text-headline-lg">
        <span lang="fr">Conditions d’utilisation</span> / <span lang="en">Terms of Service</span>
      </h1>

      <article id="fr" lang="fr" class="flex flex-col gap-sm scroll-mt-lg">
        <h2 :class="h2">
          Conditions d’utilisation de NoMoreCallCenter
        </h2>
        <p>Dernière mise à jour&nbsp;: 26 décembre 2026. Ces conditions portent sur l’application NoMoreCallCenter, son serveur, l’«&nbsp;instance&nbsp;», et le site nmcc.neomatix.ltd. En les utilisant, vous les acceptez.</p>

        <h3 :class="h3">
          Éditeur et contact
        </h3>
        <p>
          Neo Matix Limited, société immatriculée en Irlande sous le numéro 653828,
          Pod 2, The Old Station House, 15A Main Street, Blackrock, Co. Dublin, Irlande.
          Contact&nbsp;: <a class="site-link" :href="`mailto:${contact}`">{{ contact }}</a>.
        </p>

        <h3 :class="h3">
          Logiciel libre et gratuit
        </h3>
        <p>
          L’application est gratuite. Son <a class="site-link" :href="repoUrl">code source</a> est publié sous licence
          <a class="site-link" :href="`${repoUrl}/blob/main/LICENSE`">AGPL-3.0-only</a>.
          Ces conditions ne limitent aucun des droits que cette licence vous donne&nbsp;; en cas de contradiction, la licence l’emporte.
        </p>

        <h3 :class="h3">
          Serveurs auto-hébergés
        </h3>
        <p>
          Neo Matix ne propose au public ni serveur ni compte. Une instance est exploitée par la personne ou l’organisation qui l’héberge&nbsp;:
          elle en est responsable, ainsi que de ses utilisateurs, et peut fixer ses propres règles. Neo Matix n’est pas partie à votre relation avec elle.
          La <a class="site-link" href="/privacy#fr">politique de confidentialité</a> décrit les données traitées.
        </p>

        <h3 :class="h3">
          Le filtrage n’est pas garanti
        </h3>
        <p>
          Le filtrage des appels et des SMS est fait au mieux. Il peut laisser passer un appel indésirable ou bloquer à tort un appel ou un message légitime.
          <strong>Ne comptez pas sur l’application en cas d’urgence</strong>, ni pour recevoir un appel ou un message dont dépend votre sécurité.
          Vérifiez votre journal et vos règles.
        </p>

        <h3 :class="h3">
          Listes de blocage
        </h3>
        <p>
          Les listes proviennent en partie du plan de numérotation publié par l’ARCEP
          (voir le fichier <a class="site-link" :href="`${repoUrl}/blob/main/NOTICE`">NOTICE</a>).
          Elles peuvent être incomplètes, périmées ou inexactes.
        </p>

        <h3 :class="h3">
          Liste partagée
        </h3>
        <p>
          Les membres d’une instance peuvent proposer des numéros à sa liste partagée. Ne proposez rien d’illégal ou d’abusif,
          par exemple le numéro d’une personne que vous voulez seulement gêner. L’exploitant de l’instance modère les propositions.
        </p>

        <h3 :class="h3">
          Responsabilité
        </h3>
        <p>
          L’application, les listes et le site sont fournis gratuitement, «&nbsp;en l’état&nbsp;». Dans la mesure permise par la loi,
          Neo Matix ne donne aucune garantie et n’est pas responsable des dommages liés à leur utilisation,
          notamment d’un appel ou d’un message manqué, bloqué à tort ou non bloqué.
        </p>
        <p>
          Rien ici n’exclut ni ne limite une responsabilité que la loi interdit d’exclure ou de limiter,
          notamment en cas de décès ou de dommage corporel causé par une négligence, ou en cas de fraude.
          Vos droits légaux de consommateur restent entiers.
        </p>

        <h3 :class="h3">
          Modifications
        </h3>
        <p>
          Nous pouvons modifier ces conditions. Un changement important est annoncé au moins 30 jours avant de s’appliquer,
          sur cette page et dans les notes de version, avec sa raison. Si vous ne l’acceptez pas, vous pouvez cesser d’utiliser
          l’application et le site. La version en vigueur est publiée sur cette page, avec sa date.
        </p>

        <h3 :class="h3">
          Langue
        </h3>
        <p>
          En cas de divergence entre les versions française et anglaise, la version anglaise prévaut,
          sans vous priver de vos droits impératifs de consommateur.
        </p>

        <h3 :class="h3">
          Droit applicable
        </h3>
        <p>
          Le droit irlandais s’applique. Si vous êtes consommateur, cela ne vous prive pas des protections impératives
          de la loi de votre pays de résidence, ni du droit de saisir les tribunaux de ce pays quand la loi le prévoit.
        </p>
      </article>

      <article id="en" lang="en" class="flex flex-col gap-sm border-t border-system-outline-variant pt-xl scroll-mt-lg">
        <h2 :class="h2">
          NoMoreCallCenter terms of service
        </h2>
        <p>Last updated: 26 December 2026. These terms cover the NoMoreCallCenter app, its server, the “instance”, and the website nmcc.neomatix.ltd. By using them, you accept these terms.</p>

        <h3 :class="h3">
          Publisher and contact
        </h3>
        <p>
          Neo Matix Limited, incorporated in Ireland, company number 653828,
          Pod 2, The Old Station House, 15A Main Street, Blackrock, Co. Dublin, Ireland.
          Contact: <a class="site-link" :href="`mailto:${contact}`">{{ contact }}</a>.
        </p>

        <h3 :class="h3">
          Free software
        </h3>
        <p>
          The app is free of charge. Its <a class="site-link" :href="repoUrl">source code</a> is published under the
          <a class="site-link" :href="`${repoUrl}/blob/main/LICENSE`">AGPL-3.0-only</a> licence.
          These terms restrict none of the rights that licence gives you; if they conflict, the licence prevails.
        </p>

        <h3 :class="h3">
          Self-hosted servers
        </h3>
        <p>
          Neo Matix offers no server or accounts to the public. An instance is run by the person or organisation hosting it:
          they are responsible for it and for its users, and may set their own rules. Neo Matix is not a party to your relationship with them.
          The <a class="site-link" href="/privacy#en">privacy policy</a> describes the data processed.
        </p>

        <h3 :class="h3">
          No guarantee of filtering
        </h3>
        <p>
          Call and SMS filtering is best effort. It can let an unwanted call through, or wrongly block a legitimate call or message.
          <strong>Do not rely on the app for emergencies</strong>, or to receive a call or message your safety depends on.
          Check your journal and your rules.
        </p>

        <h3 :class="h3">
          Block lists
        </h3>
        <p>
          The lists come partly from the numbering plan published by ARCEP, the French telecom regulator
          (see the <a class="site-link" :href="`${repoUrl}/blob/main/NOTICE`">NOTICE</a> file).
          They may be incomplete, out of date or inaccurate.
        </p>

        <h3 :class="h3">
          Shared list
        </h3>
        <p>
          Members of an instance may propose numbers to its shared list. Do not propose anything unlawful or abusive,
          for example the number of someone you only want to bother. The operator of the instance moderates proposals.
        </p>

        <h3 :class="h3">
          Liability
        </h3>
        <p>
          The app, the lists and the website are provided free of charge, “as is”. To the extent the law allows,
          Neo Matix gives no warranty and is not liable for damage linked to their use,
          including a call or message that was missed, wrongly blocked or not blocked.
        </p>
        <p>
          Nothing here excludes or limits any liability that the law forbids excluding or limiting,
          such as for death or personal injury caused by negligence, or for fraud.
          Your statutory rights as a consumer are not affected.
        </p>

        <h3 :class="h3">
          Changes
        </h3>
        <p>
          We may change these terms. A significant change is announced at least 30 days before it takes effect,
          on this page and in the release notes, with the reason for it. If you do not accept it, you can stop using
          the app and the website. The current version is published on this page, with its date.
        </p>

        <h3 :class="h3">
          Language
        </h3>
        <p>
          If the French and English versions differ, the English version prevails,
          without removing your mandatory rights as a consumer.
        </p>

        <h3 :class="h3">
          Governing law
        </h3>
        <p>
          Irish law applies. If you are a consumer, this does not remove the mandatory protections of the law
          of your country of residence, or your right to bring proceedings in its courts where the law provides it.
        </p>
      </article>
    </main>
  </div>
</template>
